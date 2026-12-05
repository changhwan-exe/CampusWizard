package com.changhwan.campuswizard.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Criterion;
import com.changhwan.campuswizard.model.Tradeoff;
import java.util.ArrayList;
import java.util.List;

// 2단계: 원하는 시간표 문장 카드를 누른 순서대로 우선순위가 됨. 카드는 제자리에 두고 배지·요약만 바뀜
public class StepConditionFragment extends Fragment {
    private final TextView[] badges = new TextView[Criterion.values().length];
    private final View[] cards = new View[Criterion.values().length];
    private final TextView[] rankLines = new TextView[Criterion.values().length];
    private WizardViewModel wizard;
    private View btnReset;
    private TextView tvPairs;

    public StepConditionFragment() {
        super(R.layout.fragment_step_condition);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        wizard = new ViewModelProvider(requireActivity()).get(WizardViewModel.class);
        tvPairs = view.findViewById(R.id.tvPairs);
        btnReset = view.findViewById(R.id.btnReset);
        btnReset.setOnClickListener(v -> {
            wizard.ranking.clear();
            refresh();
        });

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        LinearLayout cardBox = view.findViewById(R.id.cards);
        for (Criterion c : Criterion.values()) {
            View card = inflater.inflate(R.layout.item_criterion, cardBox, false);
            ((TextView) card.findViewById(R.id.tvEmoji)).setText(c.emoji);
            ((TextView) card.findViewById(R.id.tvName)).setText(c.wishRes);
            ((TextView) card.findViewById(R.id.tvDesc)).setText(c.descRes);
            card.setOnClickListener(v -> {
                // 고른 걸 다시 누르면 빠지고 뒤 순위가 당겨짐
                if (!wizard.ranking.remove(c)) wizard.ranking.add(c);
                refresh();
            });
            cards[c.ordinal()] = card;
            badges[c.ordinal()] = card.findViewById(R.id.tvRank);
            cardBox.addView(card);
        }

        LinearLayout ranks = view.findViewById(R.id.ranks);
        for (int i = 0; i < rankLines.length; i++) {
            TextView line = new TextView(requireContext());
            line.setTextSize(15);
            line.setPadding(0, dp(6), 0, dp(6));
            rankLines[i] = line;
            ranks.addView(line);
        }
        refresh();
    }

    private void refresh() {
        List<Criterion> ranking = wizard.ranking;
        for (Criterion c : Criterion.values()) {
            int rank = ranking.indexOf(c) + 1;
            cards[c.ordinal()].setActivated(rank > 0);
            TextView badge = badges[c.ordinal()];
            badge.setText(rank > 0 ? String.valueOf(rank) : "");
            badge.getBackground().mutate().setTint(requireContext().getColor(rank > 0 ? R.color.primary : R.color.line));
        }

        for (int i = 0; i < rankLines.length; i++) {
            boolean filled = i < ranking.size();
            rankLines[i].setText(getString(R.string.rank_line, i + 1,
                    filled ? getString(ranking.get(i).nameRes) : getString(R.string.rank_empty)));
            rankLines[i].setTextColor(requireContext().getColor(filled ? R.color.ink : R.color.sub));
        }
        btnReset.setVisibility(ranking.isEmpty() ? View.INVISIBLE : View.VISIBLE);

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
        tvPairs.setVisibility(lines.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
