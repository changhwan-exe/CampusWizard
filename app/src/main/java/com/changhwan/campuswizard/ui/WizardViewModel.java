package com.changhwan.campuswizard.ui;

import androidx.lifecycle.ViewModel;
import com.changhwan.campuswizard.model.Criterion;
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

    public void toggleExpanded(String code) {
        if (!expanded.remove(code)) expanded.add(code);
        expanded.retainAll(picked.keySet());
    }
}
