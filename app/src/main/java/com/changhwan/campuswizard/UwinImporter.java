package com.changhwan.campuswizard;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

// UWIN 에서 내려받은 "수강 시간표" 엑셀(.xlsx) 읽기
// xlsx 는 XML 파일 여러 개를 묶은 zip 이라서, 라이브러리 없이 ZipInputStream 으로 풀어서 읽음
//   xl/sharedStrings.xml : 셀에 들어간 글자 목록
//   xl/worksheets/시트.xml : 셀 위치(C13)와 값, 합쳐진 셀(C13:C18 -> 수업 길이)
// 표 모양: 행 = 30분 칸("A(09:00)", "B(09:30)"), 열 = 요일(월~토)
// 셀 내용: "(G03766-03)\n모바일프로그래밍\n19-509" = (과목코드-분반) / 과목명 / 강의실
public class UwinImporter {

    static final Pattern SI = Pattern.compile("<si>(.*?)</si>", Pattern.DOTALL);
    static final Pattern T = Pattern.compile("<t[^>]*>(.*?)</t>", Pattern.DOTALL);
    static final Pattern CELL = Pattern.compile("<c\\b([^>]*?)(?:/>|>(.*?)</c>)", Pattern.DOTALL);
    static final Pattern REF = Pattern.compile("r=\"([A-Z]+)(\\d+)\"");
    static final Pattern VALUE = Pattern.compile("<v>(.*?)</v>", Pattern.DOTALL);
    static final Pattern MERGE = Pattern.compile("<mergeCell ref=\"([A-Z]+)(\\d+):([A-Z]+)(\\d+)\"");
    static final Pattern CLOCK = Pattern.compile("(\\d{1,2}):(\\d{2})");
    static final Pattern CODE = Pattern.compile("^\\(?([A-Z]{1,3}\\d{3,6}-\\d{1,3})\\)?$");

    // 엑셀 파일 -> {"strings": sharedStrings.xml, "sheet": 첫 시트 xml}
    static HashMap<String, String> unzip(InputStream in) throws IOException {
        HashMap<String, String> files = new HashMap<>();
        ZipInputStream zip = new ZipInputStream(in);
        ZipEntry entry;
        while ((entry = zip.getNextEntry()) != null) {
            String name = entry.getName();
            if (name.equals("xl/sharedStrings.xml")) {
                files.put("strings", readAll(zip));
            } else if (name.startsWith("xl/worksheets/") && name.endsWith(".xml")
                    && !name.contains("_rels") && !files.containsKey("sheet")) {
                files.put("sheet", readAll(zip));
            }
        }
        zip.close();
        return files;
    }

    static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return out.toString("UTF-8");
    }

    // 엑셀 파일 읽어서 Section 목록으로. 시간표 모양이 아니면 null
    static Importer.Result read(InputStream in, Campus campus, int firstBundle) throws IOException {
        HashMap<String, String> files = unzip(in);
        if (!files.containsKey("sheet")) return null;
        return parse(files.get("strings"), files.get("sheet"), campus, firstBundle);
    }

    static Importer.Result parse(String stringsXml, String sheetXml, Campus campus, int firstBundle) {
        // 1) 공유 문자열 목록
        ArrayList<String> strings = new ArrayList<>();
        if (stringsXml != null) {
            Matcher si = SI.matcher(stringsXml);
            while (si.find()) {
                StringBuilder sb = new StringBuilder();
                Matcher t = T.matcher(si.group(1));
                while (t.find()) sb.append(t.group(1));
                strings.add(Importer.unescape(sb.toString()));
            }
        }

        // 2) 셀 값: "C13" -> 글자
        HashMap<String, String> cells = new HashMap<>();
        int maxRow = 0;
        Matcher c = CELL.matcher(sheetXml);
        while (c.find()) {
            String attrs = c.group(1), body = c.group(2) == null ? "" : c.group(2);
            Matcher ref = REF.matcher(attrs);
            if (!ref.find()) continue;
            String text = null;
            Matcher v = VALUE.matcher(body);
            if (attrs.contains("t=\"s\"") && v.find()) {
                int index = Integer.parseInt(v.group(1).trim());
                if (index >= strings.size()) return null;   // 글자 목록이 없거나 깨진 파일
                text = strings.get(index);
            } else if (attrs.contains("t=\"inlineStr\"")) {
                Matcher t = T.matcher(body);
                StringBuilder sb = new StringBuilder();
                while (t.find()) sb.append(t.group(1));
                text = Importer.unescape(sb.toString());
            } else if (v.find()) {
                text = Importer.unescape(v.group(1));
            }
            if (text == null || text.trim().isEmpty()) continue;
            cells.put(ref.group(1) + ref.group(2), text);
            maxRow = Math.max(maxRow, Integer.parseInt(ref.group(2)));
        }

        // 3) 요일 머리줄 찾기: "월" "화" "수" "목" "금" 이 있는 열
        HashMap<String, Integer> dayOfColumn = new HashMap<>();
        for (String key : cells.keySet()) {
            int day = Section.DAYS.indexOf(cells.get(key).trim());
            if (cells.get(key).trim().length() == 1 && day >= 0) {
                dayOfColumn.put(key.replaceAll("\\d", ""), day);
            }
        }
        if (dayOfColumn.size() < 3) return null;

        // 4) 행마다 시작 시각(분): 그 행에 "(09:00)" 같은 글자가 있으면
        int[] rowMinute = new int[maxRow + 2];
        for (int r = 0; r <= maxRow + 1; r++) rowMinute[r] = -1;
        for (String key : cells.keySet()) {
            if (dayOfColumn.containsKey(key.replaceAll("\\d", ""))) continue;
            Matcher m = CLOCK.matcher(cells.get(key));
            if (m.find()) {
                int row = Integer.parseInt(key.replaceAll("[A-Z]", ""));
                rowMinute[row] = Integer.parseInt(m.group(1)) * 60 + Integer.parseInt(m.group(2));
            }
        }

        // 5) 합쳐진 셀: 왼쪽 위 셀 -> 마지막 행
        HashMap<String, Integer> lastRowOf = new HashMap<>();
        Matcher mg = MERGE.matcher(sheetXml);
        while (mg.find()) {
            lastRowOf.put(mg.group(1) + mg.group(2), Integer.parseInt(mg.group(4)));
        }

        // 6) 요일 열에 있는 수업 셀 -> 수업 칸
        Importer.Result result = new Importer.Result();
        HashMap<String, Integer> bundleOf = new HashMap<>();   // 과목코드-분반 -> 분반 번호
        int next = firstBundle;
        for (int r = 1; r <= maxRow; r++) {
            if (rowMinute[r] < 0) continue;
            for (String col : dayOfColumn.keySet()) {
                String text = cells.get(col + r);
                if (text == null) continue;
                String code = null, place = null;
                StringBuilder name = new StringBuilder();
                for (String line : text.split("\\n")) {
                    line = line.trim();
                    if (line.isEmpty()) continue;
                    Matcher cm = CODE.matcher(line);
                    if (cm.matches()) code = cm.group(1);
                    else if (Section.parseRoom(line) != null) place = line;
                    else name.append(name.length() > 0 ? " " : "").append(line);
                }
                if (name.length() == 0) continue;

                // 합쳐진 셀의 마지막 행 (표 밖이거나 시각이 없는 행이면 시각이 있는 행까지 당김)
                int last = lastRowOf.containsKey(col + r) ? lastRowOf.get(col + r) : r;
                last = Math.min(last, maxRow);
                while (last > r && rowMinute[last] < 0) last--;
                int endMinute = (rowMinute[last + 1] > rowMinute[last])
                        ? rowMinute[last + 1] : rowMinute[last] + 30;
                String key = code != null ? code : name.toString();
                if (!bundleOf.containsKey(key)) bundleOf.put(key, next++);
                result.addSlot(name.toString(), dayOfColumn.get(col), rowMinute[r], endMinute,
                        place, bundleOf.get(key), campus);
            }
        }
        return result;
    }
}
