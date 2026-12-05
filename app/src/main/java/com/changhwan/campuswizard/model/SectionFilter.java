package com.changhwan.campuswizard.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

// 과목 담기 화면의 필터. 그룹 안은 OR, 그룹끼리는 AND, 아무것도 안 고른 그룹은 통과.
// 필터를 늘리려면 GROUPS 에 한 항목만 추가하면 됨: 시트·켜진 조건 칩·결과 개수가 모두 이 표를 보고 만들어짐
public class SectionFilter {
    public static class Group {
        public final String id;
        public final String title;
        public final List<String> options;   // 고를 수 있는 값 (화면에 그대로 표시)
        final BiPredicate<Section, Set<String>> test;   // 분반, 고른 값들 -> 통과 여부
        final Predicate<SectionFilter> visibleWhen;     // 지금 선택 상태에서 이 그룹을 보여 줄지
        final boolean courseLevel;   // true: 과목의 분반 중 하나만 통과해도 과목의 모든 분반이 통과 (수강신청이 분반 구분 없이 되는 조건)

        Group(String id, String title, List<String> options, BiPredicate<Section, Set<String>> test) {
            this(id, title, options, test, f -> true, false);
        }

        Group(String id, String title, List<String> options, BiPredicate<Section, Set<String>> test,
              Predicate<SectionFilter> visibleWhen, boolean courseLevel) {
            this.id = id;
            this.title = title;
            this.options = options;
            this.test = test;
            this.visibleWhen = visibleWhen;
            this.courseLevel = courseLevel;
        }
    }

    // 켜진 조건 하나 (칩으로 보임)
    public static class Active {
        public final String groupId;
        public final String value;

        Active(String groupId, String value) {
            this.groupId = groupId;
            this.value = value;
        }
    }

    public static final String CATEGORY = "category", GRADE = "grade", TRACK = "track", AREA = "area",
            DAY = "day", CREDITS = "credits", MAJOR = "전공", LIBERAL = "교양";

    public static final List<Group> GROUPS = List.of(
            new Group(CATEGORY, "이수구분", List.of(MAJOR, LIBERAL),
                    (s, v) -> v.contains(s.isLiberal() ? LIBERAL : MAJOR)),
            // 학년은 과목 단위: 그 학년 분반이 하나라도 있으면 다른 학년 분반도 같이 신청 가능. 학년 구분이 없는 분반(0)은 통과
            new Group(GRADE, "학년", List.of("1", "2", "3", "4"),
                    (s, v) -> s.grade == 0 || v.contains(String.valueOf(s.grade)), f -> true, true),
            // 트랙은 전공에만 적용. UWINS 필터가 분반을 빠뜨리므로 분반별 트랙은 힌트일 뿐: 과목의 어느 분반이든 그 트랙이면 과목 통과.
            // 트랙이 빈 분반은 자격에 기여하지 않음(모든 트랙에 새는 것 방지). 과목에 트랙 정보가 아예 없을 때만 통과(matches 참고)
            new Group(TRACK, "트랙", List.of("컴공", "AI", "산업ICT", "데이터수학"),
                    (s, v) -> s.isLiberal() || !Collections.disjoint(s.tracks, v),
                    f -> f.has(CATEGORY, MAJOR), true),   // 트랙은 과목 단위: 다른 트랙 분반도 같이 신청 가능
            new Group(AREA, "교양 영역", List.of("기반", "균형·인본", "균형·사회", "균형·자연", "균형·과학", "균형·미래",
                    "균형·창의", "자유·언어", "자유·예술", "자유·여가", "학부"),
                    (s, v) -> v.contains(s.area),
                    f -> f.has(CATEGORY, LIBERAL), false),
            new Group(DAY, "요일", List.of("월", "화", "수", "목", "금"),
                    (s, v) -> {
                        for (Course c : s.meetings) if (v.contains(c.day.label)) return true;
                        return false;
                    }),
            new Group(CREDITS, "학점", List.of("1", "2", "3"),
                    (s, v) -> v.contains(String.valueOf(s.credits))));

    private final Map<String, Set<String>> selected = new LinkedHashMap<>();

    // shortcut: 기본값은 내 기준(2학년·컴공) 상수. 학년·트랙이 바뀌면 여기를 고칠 것
    public static SectionFilter defaults() {
        SectionFilter f = new SectionFilter();
        f.set(CATEGORY, MAJOR, true);
        f.set(GRADE, "2", true);
        f.set(TRACK, "컴공", true);
        return f;
    }

    public boolean has(String groupId, String value) {
        Set<String> v = selected.get(groupId);
        return v != null && v.contains(value);
    }

    public void set(String groupId, String value, boolean on) {
        Set<String> v = selected.computeIfAbsent(groupId, k -> new LinkedHashSet<>());
        if (on) v.add(value);
        else v.remove(value);
        // 숨겨진 그룹의 선택은 지움: 안 보이는 조건이 몰래 적용되지 않게
        for (Group g : GROUPS) if (!isVisible(g)) selected.remove(g.id);
    }

    public boolean isVisible(Group g) {
        return g.visibleWhen.test(this);
    }

    public void clear() {
        selected.clear();
    }

    // 켜진 조건들 (그룹 표 순서)
    public List<Active> actives() {
        List<Active> list = new ArrayList<>();
        for (Group g : GROUPS) {
            Set<String> v = isVisible(g) ? selected.get(g.id) : null;
            if (v != null) for (String value : g.options) if (v.contains(value)) list.add(new Active(g.id, value));
        }
        return list;
    }

    public boolean matches(Section s) {
        return matches(s, List.of(s));
    }

    // courseSections: s 가 속한 과목의 모든 분반. 과목 단위 그룹(트랙)은 이 중 하나만 통과해도 통과
    public boolean matches(Section s, List<Section> courseSections) {
        for (Group g : GROUPS) {
            Set<String> v = selected.get(g.id);
            if (v == null || v.isEmpty()) continue;
            boolean ok = false;
            if (g.courseLevel) {
                for (Section c : courseSections) ok |= g.test.test(c, v);
                if (g.id.equals(TRACK)) ok |= !hasTrackData(courseSections);   // 트랙 정보가 하나도 없으면 거르지 않음
            } else {
                ok = g.test.test(s, v);
            }
            if (!ok) return false;
        }
        return true;
    }

    private static boolean hasTrackData(List<Section> courseSections) {
        for (Section c : courseSections) if (!c.tracks.isEmpty()) return true;
        return false;
    }
}
