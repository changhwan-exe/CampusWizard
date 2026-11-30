package com.changhwan.campuswizard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

// 시간표 불러오기 (UWIN 엑셀, 에브리타임 XML, 캡처 이미지 OCR) 확인
public class ImportTest {

    Campus campus = new Campus(new String[]{"7,0,0,1", "19,100,0,1"});

    // ---------- UWIN 엑셀 ----------

    // 실제 UWIN 파일과 같은 모양의 작은 xlsx 를 메모리에서 만듦
    static byte[] makeXlsx() throws Exception {
        String[] strings = {
                "교시", "구분", "월", "화", "수", "목", "금", "토",
                "1교시", "A(09:00)", "B(09:30)", "2교시", "A(10:00)", "B(10:30)",
                "3교시", "A(11:00)", "B(11:30)", "4교시", "A(12:00)", "B(12:30)",
                "5교시", "A(13:00)", "B(13:30)",
                "(G03766-03)\n모바일프로그래밍\n19-509",       // 23
                "(EN0113-01)\n자료구조및알고리즘\n7-615",      // 24
        };
        StringBuilder ss = new StringBuilder("<sst>");
        for (String s : strings) ss.append("<si><t xml:space=\"preserve\">").append(s).append("</t></si>");
        ss.append("</sst>");

        StringBuilder sheet = new StringBuilder("<worksheet><sheetData>");
        sheet.append(row(4, "A", 0, "B", 1, "C", 2, "D", 3, "E", 4, "H", 5, "I", 6, "J", 7));
        sheet.append(row(7, "A", 8, "B", 9, "H", 23));        // 목 09:00 모바일 (H7:H10)
        sheet.append(row(8, "B", 10));
        sheet.append(row(9, "A", 11, "B", 12));
        sheet.append(row(10, "B", 13));
        sheet.append(row(11, "A", 14, "B", 15, "E", 23));     // 수 11:00 모바일 (E11:G12)
        sheet.append(row(12, "B", 16));
        sheet.append(row(13, "A", 17, "B", 18, "D", 24));     // 화 12:00 자료구조 (D13:D15)
        sheet.append(row(14, "B", 19));
        sheet.append(row(15, "A", 20, "B", 21));
        sheet.append(row(16, "B", 22));
        sheet.append("</sheetData><mergeCells><mergeCell ref=\"E4:G4\"/><mergeCell ref=\"H7:H10\"/>")
                .append("<mergeCell ref=\"E11:G12\"/><mergeCell ref=\"D13:D15\"/></mergeCells></worksheet>");

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ZipOutputStream zip = new ZipOutputStream(bytes);
        zip.putNextEntry(new ZipEntry("xl/sharedStrings.xml"));
        zip.write(ss.toString().getBytes("UTF-8"));
        zip.putNextEntry(new ZipEntry("xl/worksheets/Sheet1.xml"));
        zip.write(sheet.toString().getBytes("UTF-8"));
        zip.close();
        return bytes.toByteArray();
    }

    // row(7, "A", 8, "H", 22) -> <row r="7"><c r="A7" t="s"><v>8</v></c>...</row>
    static String row(int r, Object... cells) {
        StringBuilder sb = new StringBuilder("<row r=\"" + r + "\">");
        for (int i = 0; i < cells.length; i += 2) {
            sb.append("<c r=\"").append(cells[i]).append(r).append("\" s=\"1\" t=\"s\"><v>")
                    .append(cells[i + 1]).append("</v></c>");
        }
        return sb.append("</row>").toString();
    }

    @Test
    public void uwinExcel() throws Exception {
        Importer.Result r = UwinImporter.read(new ByteArrayInputStream(makeXlsx()), campus, 0);
        assertNotNull(r);
        assertEquals(2, r.courses.size());

        Section thu = find(r.sections, "모바일프로그래밍", 3);
        assertEquals(1, thu.start);    // 09:00 ~ 11:00 -> 1~2교시
        assertEquals(2, thu.end);
        assertEquals("19-509", thu.roomText());
        Section wed = find(r.sections, "모바일프로그래밍", 2);
        assertEquals(3, wed.start);    // 11:00 ~ 12:00 -> 3교시
        assertEquals(3, wed.end);
        assertEquals(thu.bundle, wed.bundle);   // 같은 과목코드-분반 -> 한 분반

        Section tue = find(r.sections, "자료구조및알고리즘", 1);
        assertEquals(4, tue.start);    // 12:00 ~ 13:30 -> 4~5교시
        assertEquals(5, tue.end);
        assertTrue(tue.bundle != thu.bundle);
    }

    // ---------- 에브리타임 XML ----------

    @Test
    public void everytimeXml() {
        String xml = "<response><table year=\"2026\" semester=\"2\">"
                + "<subject id=\"1\"><name value=\"모바일프로그래밍\"/><professor value=\"x\"/><time value=\"\">"
                + "<data day=\"3\" starttime=\"108\" endtime=\"130\" place=\"19-509\"/>"
                + "<data day=\"2\" starttime=\"132\" endtime=\"142\" place=\"19-509\"/></time></subject>"
                + "<subject id=\"2\"><name value=\"원격 교양\"/><time value=\"\">"
                + "<data day=\"0\" starttime=\"108\" endtime=\"126\" place=\"\"/></time></subject>"
                + "</table></response>";
        assertTrue(EverytimeImporter.hasTable(xml));
        assertEquals("4OY93SPzEMJYFKXmCvDh", EverytimeImporter.extractId("https://everytime.kr/@4OY93SPzEMJYFKXmCvDh"));

        Importer.Result r = EverytimeImporter.parse(xml, campus, 5);
        assertEquals(2, r.sections.size());
        assertEquals(1, r.skipped.size());   // 강의실 없는 수업
        Section thu = find(r.sections, "모바일프로그래밍", 3);
        assertEquals(1, thu.start);   // 09:00~10:50
        assertEquals(2, thu.end);
        assertEquals(5, thu.bundle);
    }

    @Test
    public void mergeSkipsDuplicates() {
        ArrayList<Section> list = new ArrayList<>();
        Importer.Result r = EverytimeImporter.parse("<table><subject><name value=\"A\"/>"
                + "<data day=\"0\" starttime=\"108\" endtime=\"126\" place=\"7-211\"/>"
                + "<data day=\"2\" starttime=\"108\" endtime=\"114\" place=\"7-211\"/></subject></table>", campus, 0);
        assertEquals(0, Importer.merge(list, r.sections));
        assertEquals(2, list.size());
        Section.numbering(list);

        // 같은 분반을 다시 불러오면 건너뜀 (수업 칸 순서가 달라도)
        ArrayList<Section> again = new ArrayList<>();
        again.add(copy(list.get(1), 9));
        again.add(copy(list.get(0), 9));
        assertEquals(1, Importer.merge(list, again));
        assertEquals(2, list.size());
        assertEquals(1, Section.groupSizes(list)[0]);   // 분반 1개 (수업 칸 2개)
    }

    // ---------- 캡처 이미지 OCR ----------
    // 에브리타임 캡처와 같은 배치: 머리줄 0~40px, 한 시간 = 80px (9시 칸이 y 40~120), 요일 열 폭 180px

    static final int WHITE = 0xFFFFFFFF, BLUE = 0xFFDDE6F5, YELLOW = 0xFFFFF6CC, GRID = 0xFFE5E5E5;

    @Test
    public void ocrEverytimeLayout() {
        final int w = 960, h = 760;
        final int[][] img = new int[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean line = (y >= 40 && (y - 40) % 80 == 0) || (x >= 60 && (x - 60) % 180 == 0);
                img[y][x] = line ? GRID : WHITE;
            }
        }
        fill(img, 601, 40, 779, 186, BLUE);    // 목 09:00~10:50 모바일
        fill(img, 421, 200, 599, 266, BLUE);   // 수 11:00~11:50 모바일
        fill(img, 781, 120, 959, 266, YELLOW); // 금 10:00~11:50 시스템

        ArrayList<TimetableOcr.Line> lines = new ArrayList<>();
        String[] days = {"월", "화", "수", "목", "금"};
        for (int d = 0; d < 5; d++) lines.add(new TimetableOcr.Line(days[d], 145 + d * 180, 12, 157 + d * 180, 28));
        for (int hr = 9; hr <= 17; hr++) {
            int cy = 40 + (hr - 9) * 80 + 40;
            lines.add(new TimetableOcr.Line(hr + "시", 18, cy - 8, 42, cy + 8));
        }
        lines.add(new TimetableOcr.Line("모바일프로그래밍", 603, 42, 720, 60));
        lines.add(new TimetableOcr.Line("홍길동", 603, 63, 640, 79));
        lines.add(new TimetableOcr.Line("19-5O9", 603, 80, 645, 95));   // O 를 0 으로 고쳐야 함
        lines.add(new TimetableOcr.Line("모바일 프로그래밍", 423, 202, 540, 220));   // 띄어쓰기가 달라도 같은 분반
        lines.add(new TimetableOcr.Line("홍길동", 423, 223, 460, 239));
        lines.add(new TimetableOcr.Line("19-509", 423, 240, 465, 255));
        lines.add(new TimetableOcr.Line("시스템 프로그래밍", 783, 122, 900, 140));   // 띄어쓰기가 끼어도 같은 과목
        lines.add(new TimetableOcr.Line("김철수", 783, 143, 820, 159));
        lines.add(new TimetableOcr.Line("7-221", 783, 160, 818, 175));

        TimetableOcr ocr = new TimetableOcr(lines, new TimetableOcr.Pixels() {
            public int width() {
                return w;
            }

            public int height() {
                return h;
            }

            public int rgb(int x, int y) {
                return img[y][x];
            }
        });
        Campus c = new Campus(new String[]{"7,0,0,1", "19,100,0,1"});
        Importer.Result r = ocr.read(c, 0);
        assertEquals(null, ocr.error);
        StringBuilder got = new StringBuilder();
        for (Section s : r.sections) got.append(s.name).append(s.day).append(s.start).append(s.end).append(" ");
        assertEquals("읽은 칸: " + got + " / 못 읽음: " + r.skipped, 3, r.sections.size());

        Section thu = find(r.sections, "모바일프로그래밍", 3);
        assertEquals("19-509", thu.roomText());
        assertEquals(1, thu.start);
        assertEquals(2, thu.end);
        Section wed = find(r.sections, "모바일프로그래밍", 2);
        assertEquals(3, wed.start);
        assertEquals(3, wed.end);
        assertEquals(thu.bundle, wed.bundle);   // 과목명이 같으면 한 분반

        Section fri = find(r.sections, "시스템프로그래밍", 4);
        assertEquals(2, fri.start);   // 10:00~11:50 -> 2~3교시
        assertEquals(3, fri.end);
    }

    // 리뷰 반영: 이름 정리, 강의실 부분만 O->0 고치기
    @Test
    public void cleanNameAndFix() {
        assertEquals("인공지능기초및응용", Importer.cleanName("인공지능기초 및응용"));
        assertEquals("인공지능기초및응용", Importer.cleanName(" 인공지능기초  및 응용 "));
        assertEquals("College English 1", Importer.cleanName("College  English 1"));
        assertEquals("AI 기초", Importer.cleanName("AI 기초"));
        assertEquals("모바일프로그래밍", Importer.cleanName("모바일,프로그래밍"));   // 쉼표는 저장 형식 구분자

        assertEquals("College English 1", TimetableOcr.fix(new TimetableOcr.Line("College English 1", 0, 0, 1, 1)).text);
        assertEquals("19-509", TimetableOcr.fix(new TimetableOcr.Line("19-5O9", 0, 0, 1, 1)).text);
        assertEquals("Python 2 7-211", TimetableOcr.fix(new TimetableOcr.Line("Python 2 7–2l1", 0, 0, 1, 1)).text);
    }

    static void fill(int[][] img, int x1, int y1, int x2, int y2, int color) {
        for (int y = y1; y < y2; y++) {
            for (int x = x1; x < x2; x++) img[y][x] = color;
        }
    }

    static Section copy(Section s, int bundle) {
        Section t = new Section(s.name, s.day, s.start, s.end, s.building, s.room);
        t.bundle = bundle;
        return t;
    }

    static Section find(ArrayList<Section> list, String name, int day) {
        for (Section s : list) {
            if (s.name.equals(name) && s.day == day) return s;
        }
        throw new AssertionError(name + " " + day + " 없음: " + list.size() + "칸");
    }
}
