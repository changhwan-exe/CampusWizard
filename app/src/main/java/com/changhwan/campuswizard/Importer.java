package com.changhwan.campuswizard;

import java.util.ArrayList;
import java.util.Collections;

// 시간표 불러오기 공통 부분 (UWIN 엑셀, 에브리타임 링크가 함께 씀)
// 1) 수업 한 칸을 검사해서 Section 으로 만들기  2) 이미 담은 목록에 겹치지 않게 합치기
public class Importer {

    // 불러온 결과
    static class Result {
        ArrayList<Section> sections = new ArrayList<>();   // 담을 수업 칸
        ArrayList<String> courses = new ArrayList<>();     // 과목명 (중복 없이)
        ArrayList<String> skipped = new ArrayList<>();     // 못 담은 수업 칸 설명

        // 수업 한 칸 추가. startMin, endMin 은 0시부터 분 (09:00 = 540)
        // 앱은 1교시(09:00)~9교시(17:50) 한 시간 단위라서 걸치는 교시를 모두 포함하도록 맞춤
        void addSlot(String name, int day, int startMin, int endMin, String place, int bundle, Campus campus) {
            name = cleanName(name);
            if (name.isEmpty()) return;
            int start = Math.floorDiv(startMin - 540, 60) + 1;   // 09:00 -> 1교시, 13:30 -> 5교시
            int end = (int) Math.ceil((endMin - 540) / 60.0);    // 11:00 -> 2교시, 13:30 -> 5교시

            if (day < 0 || day > 4) {
                skipped.add(name + " (주말 수업)");
                return;
            }
            if (start < 1 || end > 9 || end < start) {
                skipped.add(name + " (1~9교시 밖 시간)");
                return;
            }
            int[] room = Section.parseRoom(place == null ? "" : place);
            if (room == null) {
                skipped.add(name + " (강의실 " + (place == null || place.trim().isEmpty()
                        ? "없음" : "'" + place.trim() + "' 못 읽음") + ")");
                return;
            }
            if (!campus.has(room[0])) {
                skipped.add(name + " (" + room[0] + "호관은 지도에 없음)");
                return;
            }
            Section s = new Section(name, day, start, end, room[0], room[1]);
            s.bundle = bundle;
            sections.add(s);
            if (!courses.contains(name)) courses.add(name);
        }
    }

    // 과목명 정리: 쉼표 빼기(저장 형식이 쉼표로 나뉨), 한글과 한글 사이 띄어쓰기 지우기
    // 글자 인식이 "인공지능기초및응용"을 "인공지능기초 및응용"처럼 읽는 경우가 있어서 같은 과목으로 맞춤
    // (영어 과목명 "College English" 의 띄어쓰기는 그대로 둠)
    static boolean isHangul(char c) {
        return c >= '가' && c <= '힣';
    }

    static String cleanName(String name) {
        String t = name.replace(",", " ").trim();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (Character.isWhitespace(c)) {
                // 공백이 여러 개 이어질 수 있으니 공백 앞뒤의 글자를 찾아서 확인
                int next = i;
                while (next < t.length() && Character.isWhitespace(t.charAt(next))) next++;
                boolean between = sb.length() > 0 && next < t.length()
                        && isHangul(sb.charAt(sb.length() - 1)) && isHangul(t.charAt(next));
                if (!between) sb.append(' ');
                i = next - 1;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // 이미 담은 목록에 합치기. 시간·강의실까지 똑같은 분반은 건너뜀. 건너뛴 분반 수를 돌려줌
    static int merge(ArrayList<Section> list, ArrayList<Section> imported) {
        ArrayList<String> have = new ArrayList<>();
        for (Section s : list) {
            String key = signature(list, s);
            if (!have.contains(key)) have.add(key);
        }
        ArrayList<Integer> done = new ArrayList<>();
        int duplicates = 0;
        for (Section s : imported) {
            if (done.contains(s.bundle)) continue;
            done.add(s.bundle);
            if (have.contains(signature(imported, s))) {
                duplicates++;
                continue;
            }
            for (Section t : imported) {
                if (t.bundle == s.bundle) list.add(t);
            }
        }
        return duplicates;
    }

    // 분반 하나를 문자열로: "과목명|[요일/시작/끝/강의실, ...]" (수업 칸 순서와 상관없이 같은 값)
    static String signature(ArrayList<Section> list, Section s) {
        ArrayList<String> keys = new ArrayList<>();
        for (Section t : list) {
            if (t.sameBundle(s)) keys.add(t.slotKey());
        }
        Collections.sort(keys);
        return s.name + "|" + keys;
    }

    // XML 특수문자 되돌리기 (&amp; -> &)
    static String unescape(String text) {
        return text.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&apos;", "'").replace("&#10;", "\n")
                .replace("&amp;", "&");
    }
}
