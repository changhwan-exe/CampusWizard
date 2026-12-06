package com.changhwan.campuswizard.ui;

import androidx.lifecycle.ViewModel;
import com.changhwan.campuswizard.model.Candidate;
import com.changhwan.campuswizard.model.Course;
import com.changhwan.campuswizard.model.Criterion;
import com.changhwan.campuswizard.model.Section;
import com.changhwan.campuswizard.model.SectionFilter;
import com.changhwan.campuswizard.model.TimetableMaker;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 마법사 단계들이 함께 쓰는 상태 (화면을 돌려도 남음)
public class WizardViewModel extends ViewModel {
    // 담은 과목: 과목번호 -> 후보로 남긴 분반 번호들. 과목을 담으면 모든 분반이 들어 있고, 분반이 하나도 안 남으면 과목도 빠짐
    public final Map<String, Set<String>> picked = new LinkedHashMap<>();

    // 분반 행을 펼쳐 둔 과목번호들 (담았다고 자동으로 펼치지 않고, 오른쪽 버튼으로만 펼침). 담은 과목만 펼칠 수 있음
    public final Set<String> expanded = new HashSet<>();

    // 1단계 필터 조건 (이전 단계로 돌아와도 유지)
    public final SectionFilter filter = SectionFilter.defaults();

    // 고른 우선순위 조건 (index 0 이 1순위)
    public final List<Criterion> ranking = new ArrayList<>();

    // 과목을 담으면 모든 분반이 남고, 이미 담았으면 뺌
    public void togglePicked(String code, List<String> allNumbers) {
        if (picked.remove(code) == null) picked.put(code, new LinkedHashSet<>(allNumbers));
        expanded.retainAll(picked.keySet());
    }

    // 분반 하나를 남기거나 뺌. 하나도 안 남으면 과목도 뺌
    public void toggleSection(String code, String number) {
        Set<String> chosen = picked.get(code);
        if (chosen == null) return;
        if (!chosen.remove(number)) chosen.add(number);
        if (chosen.isEmpty()) picked.remove(code);
        expanded.retainAll(picked.keySet());
    }

    // 3단계에서 보여 줄 추천 시간표들, 가능한 조합 전체(정렬됨), 그중 지금 고른 것 (추천 밖 조합일 수도 있음)
    public final List<Candidate> candidates = new ArrayList<>();
    public final List<Candidate> allCandidates = new ArrayList<>();
    public TimetableMaker.SortBy sortBy = TimetableMaker.SortBy.RANKING;
    public Candidate chosen;

    // 담은 과목의 남긴 분반들로 추천을 새로 만듦 (all: 개설강좌 전체)
    public void plan(List<Section> all, TimetableMaker.Mover mover) {
        Map<String, List<Section>> groups = new LinkedHashMap<>();
        for (String code : picked.keySet()) groups.put(code, new ArrayList<>());
        for (Section s : all) {
            Set<String> chosen = picked.get(s.code);
            if (chosen != null && chosen.contains(s.number)) groups.get(s.code).add(s);
        }
        List<Candidate> pool = TimetableMaker.pool(new ArrayList<>(groups.values()), mover);
        candidates.clear();
        candidates.addAll(TimetableMaker.recommend(pool, ranking));
        allCandidates.clear();
        allCandidates.addAll(pool);
        sortAll(TimetableMaker.SortBy.RANKING);
        chosen = candidates.isEmpty() ? null : candidates.get(0);
    }

    // 전체 목록을 그 기준으로 다시 정렬
    public void sortAll(TimetableMaker.SortBy by) {
        sortBy = by;
        TimetableMaker.sort(allCandidates, by, ranking);
    }

    // 고른 추천의 수업 블록들 (메인 시간표로 돌려줄 값)
    public ArrayList<Course> selectedMeetings() {
        return new ArrayList<>(chosen.meetings);
    }

    public void toggleExpanded(String code) {
        if (!expanded.remove(code)) expanded.add(code);
        expanded.retainAll(picked.keySet());
    }
}
