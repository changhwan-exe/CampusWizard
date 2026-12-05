package com.changhwan.campuswizard.model;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 수업 한 칸 (요일 하나 + 교시 + 강의실)
// 월·수처럼 일주일에 두 번 하는 분반은 bundle 번호가 같은 Section 여러 개로 나타냄
public class Section {
    public static final String DAYS = "월화수목금";

    public String name;      // 과목명
    public int day;          // 요일 (0=월 ~ 4=금)
    public int start, end;   // 시작 교시, 끝 교시 (1~9)
    public int building;     // 건물 (호관 번호)
    public int room;         // 호수 (7-211 이면 211)
    public int floor;        // 층
    public int bundle = -1;  // 분반 번호 (-1 이면 numbering 때 새 번호)
    public int group;        // 과목 그룹 번호 (과목명이 같으면 같은 그룹)
    public int no;           // 그룹 안에서 몇 번째 분반인지 (1부터)

    public Section(String name, int day, int start, int end, int building, int room) {
        this.name = name;
        this.day = day;
        this.start = start;
        this.end = end;
        this.building = building;
        this.room = room;
        this.floor = floorOf(room);
    }

    // 211 -> 2층, 1012 -> 10층
    public static int floorOf(int room) {
        return Math.max(1, room / 100);
    }

    // "7-211" -> {7, 211}, 형식이 틀리면 null
    public static final Pattern ROOM_PATTERN = Pattern.compile("^(\\d{1,3})\\s*(?:-|호관)\\s*(\\d{3,4})\\s*호?$");

    public static int[] parseRoom(String text) {
        Matcher m = ROOM_PATTERN.matcher(text.trim());
        if (!m.matches()) return null;
        return new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))};
    }

    // "과목,월,1,3,7-411[,분반]" -> Section
    public static Section fromLine(String line) {
        String[] p = line.split(",");
        int[] r = parseRoom(p[4]);
        Section s = new Section(p[0], DAYS.indexOf(p[1]),
                Integer.parseInt(p[2]), Integer.parseInt(p[3]), r[0], r[1]);
        if (p.length > 5) s.bundle = Integer.parseInt(p[5]);
        return s;
    }

    // Section -> 한 줄 (인텐트로 넘길 때 사용)
    public String toLine() {
        return name + "," + DAYS.charAt(day) + "," + start + "," + end + "," + roomText() + "," + bundle;
    }

    // 같은 분반인지
    public boolean sameBundle(Section other) {
        return name.equals(other.name) && bundle == other.bundle;
    }

    // 중복 확인용 키
    public String slotKey() {
        return day + "/" + start + "/" + end + "/" + roomText();
    }

    public String dayText() {
        return String.valueOf(DAYS.charAt(day));
    }

    // n교시 시작 시각 (1교시 = 09:00)
    public static String periodStart(int period) {
        return String.format("%02d:00", period + 8);
    }

    // n교시 끝나는 시각 (50분 수업)
    public static String periodEnd(int period) {
        return String.format("%02d:50", period + 8);
    }

    // "월요일 1~3교시", 한 교시면 "월요일 4교시"
    public String timeText() {
        return dayText() + "요일 " + (start == end ? start + "교시" : start + "~" + end + "교시");
    }

    // "09:00–11:50"
    public String clockText() {
        return periodStart(start) + "–" + periodEnd(end);
    }

    // "7-211"
    public String roomText() {
        return building + "-" + room;
    }

    public boolean overlaps(Section other) {
        return day == other.day && start <= other.end && other.start <= end;
    }

    // 비어 있는 다음 분반 번호
    public static int nextBundle(ArrayList<Section> list) {
        int next = 0;
        for (Section s : list) next = Math.max(next, s.bundle + 1);
        return next;
    }

    // 과목별 그룹 번호, 분반 번호를 매기고 정렬
    public static void numbering(ArrayList<Section> list) {
        int next = nextBundle(list);
        for (Section s : list) {
            if (s.bundle < 0) s.bundle = next++;   // 직접 추가한 칸은 새 분반
        }
        ArrayList<String> names = new ArrayList<>();
        for (Section s : list) {
            if (!names.contains(s.name)) names.add(s.name);
        }
        ArrayList<Section> sorted = new ArrayList<>();
        for (int g = 0; g < names.size(); g++) {
            ArrayList<Integer> bundles = new ArrayList<>();   // 이 과목의 분반 번호들 (담은 순서)
            for (Section s : list) {
                if (s.name.equals(names.get(g)) && !bundles.contains(s.bundle)) bundles.add(s.bundle);
            }
            for (int b = 0; b < bundles.size(); b++) {
                for (Section s : list) {
                    if (s.name.equals(names.get(g)) && s.bundle == bundles.get(b)) {
                        s.group = g;
                        s.no = b + 1;
                        sorted.add(s);
                    }
                }
            }
        }
        list.clear();
        list.addAll(sorted);
    }

    // 과목(그룹)별 -> 분반별로 수업 칸 묶기: result.get(그룹).get(분반) = 그 분반의 수업 칸들
    public static ArrayList<ArrayList<ArrayList<Section>>> bundles(ArrayList<Section> list) {
        ArrayList<ArrayList<ArrayList<Section>>> groups = new ArrayList<>();
        for (int g = 0; g < groupCount(list); g++) groups.add(new ArrayList<ArrayList<Section>>());
        for (Section s : list) {
            ArrayList<ArrayList<Section>> group = groups.get(s.group);
            while (group.size() < s.no) group.add(new ArrayList<Section>());
            group.get(s.no - 1).add(s);
        }
        return groups;
    }

    public static int groupCount(ArrayList<Section> list) {
        int max = -1;
        for (Section s : list) max = Math.max(max, s.group);
        return max + 1;
    }

    // 그룹마다 분반이 몇 개인지 (수업 칸 수가 아니라 분반 수)
    public static int[] groupSizes(ArrayList<Section> list) {
        int[] sizes = new int[groupCount(list)];
        for (Section s : list) sizes[s.group] = Math.max(sizes[s.group], s.no);
        return sizes;
    }

    // 담은 분반 수 (월·수 두 칸짜리 분반도 1개로 셈)
    public static int bundleCount(ArrayList<Section> list) {
        int total = 0;
        for (int size : groupSizes(list)) total += size;
        return total;
    }

    // 겹침을 따지기 전 조합 수 (분반 수끼리 곱)
    public static long comboCount(ArrayList<Section> list) {
        if (list.isEmpty()) return 0;
        long total = 1;
        for (int size : groupSizes(list)) total *= size;
        return total;
    }

    public static String[] toLines(ArrayList<Section> list) {
        String[] lines = new String[list.size()];
        for (int i = 0; i < list.size(); i++) lines[i] = list.get(i).toLine();
        return lines;
    }

    public static ArrayList<Section> fromLines(String[] lines) {
        ArrayList<Section> list = new ArrayList<>();
        if (lines == null) return list;
        for (String line : lines) list.add(fromLine(line));
        numbering(list);
        return list;
    }
}
