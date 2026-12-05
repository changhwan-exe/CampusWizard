package com.changhwan.campuswizard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// 2단계: 조건 카드를 눌러 순위에 담고 ▲▼로 순서를 바꿈. 담은 카드는 위에 순위순으로 모임
public class StepConditionFragment extends Fragment {
    private WizardViewModel wizard;
    private LinearLayout container;
    private TextView tvPairs;

    public StepConditionFragment() {
        super(R.layout.fragment_step_condition);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        wizard = new ViewModelProvider(requireActivity()).get(WizardViewModel.class);
        container = view.findViewById(R.id.cards);
        tvPairs = view.findViewById(R.id.tvPairs);
        refresh();
    }

    // 카드는 3장뿐이라 바뀔 때마다 통째로 다시 만듦
    private void refresh() {
        List<Criterion> ranking = wizard.ranking;
        container.removeAllViews();
        for (int i = 0; i < ranking.size(); i++) container.addView(card(ranking.get(i), i));
        for (Criterion c : Criterion.values()) {
            if (!ranking.contains(c)) container.addView(card(c, -1));
        }

        // 고른 조건끼리 부딪히는 쌍만 한 줄씩 안내
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < ranking.size(); i++) {
            for (int j = i + 1; j < ranking.size(); j++) {
                Tradeoff t = Tradeoff.find(ranking.get(i), ranking.get(j));
                if (t == null) continue;
                lines.add(getString(R.string.tradeoff_line,
                        getString(ranking.get(i).nameRes), getString(ranking.get(j).nameRes), getString(t.textRes)));
            }
        }
        tvPairs.setText(String.join("\n", lines));
    }

    // index: 순위(0부터), 안 담았으면 -1
    private View card(Criterion c, int index) {
        View card = LayoutInflater.from(requireContext()).inflate(R.layout.item_criterion, container, false);
        boolean ranked = index >= 0;
        ((TextView) card.findViewById(R.id.tvName)).setText(c.nameRes);
        ((TextView) card.findViewById(R.id.tvDesc)).setText(c.descRes);
        card.setActivated(ranked);

        TextView badge = card.findViewById(R.id.tvRank);
        badge.setText(ranked ? String.valueOf(index + 1) : "");
        badge.getBackground().mutate().setTint(requireContext().getColor(ranked ? R.color.primary : R.color.line));

        View add = card.findViewById(R.id.tvAdd), up = card.findViewById(R.id.btnUp),
                down = card.findViewById(R.id.btnDown), remove = card.findViewById(R.id.btnRemove);
        add.setVisibility(ranked ? View.GONE : View.VISIBLE);
        up.setVisibility(!ranked ? View.GONE : index > 0 ? View.VISIBLE : View.INVISIBLE);   // 자리는 남겨 버튼 줄을 맞춤
        down.setVisibility(!ranked ? View.GONE : index < wizard.ranking.size() - 1 ? View.VISIBLE : View.INVISIBLE);
        remove.setVisibility(ranked ? View.VISIBLE : View.GONE);
        up.setRotation(180);   // 화살표 아이콘은 아래 방향 하나뿐이라 돌려 씀

        if (ranked) {
            up.setOnClickListener(v -> move(index, index - 1));
            down.setOnClickListener(v -> move(index, index + 1));
            remove.setOnClickListener(v -> {
                wizard.ranking.remove(c);
                refresh();
            });
        } else {
            // 담은 카드의 몸통은 눌러도 반응 없음 (실수로 빠지는 것 방지)
            card.setOnClickListener(v -> {
                wizard.ranking.add(c);
                refresh();
            });
        }
        return card;
    }

    private void move(int from, int to) {
        Collections.swap(wizard.ranking, from, to);
        refresh();
    }
}
