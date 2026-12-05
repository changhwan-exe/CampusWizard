package com.changhwan.campuswizard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import java.util.List;

// 2단계: 조건 카드를 누른 순서대로 1, 2, 3순위가 매겨지고, 고른 조건들의 관계를 아래에 안내
public class StepConditionFragment extends Fragment {
    private WizardViewModel wizard;
    private final View[] cards = new View[Criterion.values().length];
    private TextView tvSummary, tvPairs;

    public StepConditionFragment() {
        super(R.layout.fragment_step_condition);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        wizard = new ViewModelProvider(requireActivity()).get(WizardViewModel.class);
        tvSummary = view.findViewById(R.id.tvSummary);
        tvPairs = view.findViewById(R.id.tvPairs);

        LinearLayout container = view.findViewById(R.id.cards);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Criterion c : Criterion.values()) {
            View card = inflater.inflate(R.layout.item_criterion, container, false);
            ((TextView) card.findViewById(R.id.tvName)).setText(c.nameRes);
            ((TextView) card.findViewById(R.id.tvDesc)).setText(c.descRes);
            card.setOnClickListener(v -> {
                // 고른 걸 다시 누르면 빠지고 뒤 순위가 당겨짐
                if (!wizard.ranking.remove(c)) wizard.ranking.add(c);
                refresh();
            });
            cards[c.ordinal()] = card;
            container.addView(card);
        }
        refresh();
    }

    private void refresh() {
        List<Criterion> ranking = wizard.ranking;
        for (Criterion c : Criterion.values()) {
            View card = cards[c.ordinal()];
            int rank = ranking.indexOf(c) + 1;
            TextView badge = card.findViewById(R.id.tvRank);
            badge.setText(rank > 0 ? String.valueOf(rank) : "");
            badge.getBackground().mutate().setTint(requireContext().getColor(rank > 0 ? R.color.primary : R.color.line));
            card.setActivated(rank > 0);
        }

        // 고른 조건끼리 모든 쌍의 관계를 모아 안내 (순위 순서대로)
        StringBuilder pairs = new StringBuilder();
        boolean conflict = false, mild = false;
        for (int i = 0; i < ranking.size(); i++) {
            for (int j = i + 1; j < ranking.size(); j++) {
                Tradeoff t = Tradeoff.find(ranking.get(i), ranking.get(j));
                if (t == null) continue;
                conflict |= t.kind == Tradeoff.Kind.CONFLICT;
                mild |= t.kind == Tradeoff.Kind.MILD;
                if (pairs.length() > 0) pairs.append('\n');
                pairs.append(getString(R.string.tradeoff_line, getString(t.kind.labelRes),
                        getString(ranking.get(i).nameRes), getString(ranking.get(j).nameRes), getString(t.textRes)));
            }
        }
        tvSummary.setText(ranking.size() < 2 ? R.string.sum_few
                : conflict ? R.string.sum_conflict : mild ? R.string.sum_mild : R.string.sum_good);
        tvPairs.setText(pairs);
    }
}
