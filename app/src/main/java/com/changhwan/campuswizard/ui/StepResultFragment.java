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
import com.changhwan.campuswizard.model.Candidate;
import com.changhwan.campuswizard.model.Criterion;
import java.util.ArrayList;
import java.util.List;

// 3단계: 우선순위로 거른 추천 시간표를 탭으로 고르며 큰 시간표로 확인
public class StepResultFragment extends Fragment {
    private WizardViewModel wizard;
    private TimetableController controller;
    private final List<View> tabs = new ArrayList<>();
    private TextView tvSummary;

    public StepResultFragment() {
        super(R.layout.fragment_step_result);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        wizard = new ViewModelProvider(requireActivity()).get(WizardViewModel.class);
        tvSummary = view.findViewById(R.id.tvSummary);
        View timetable = view.findViewById(R.id.timetable);
        controller = new TimetableController(timetable);

        if (wizard.candidates.isEmpty()) {
            timetable.setVisibility(View.GONE);
            tvSummary.setVisibility(View.GONE);
            view.findViewById(R.id.tvEmpty).setVisibility(View.VISIBLE);
            return;
        }
        List<String> mine = new ArrayList<>();
        for (Criterion c : wizard.ranking) mine.add(c.emoji + " " + getString(c.nameRes));
        ((TextView) view.findViewById(R.id.tvPriority)).setText(getString(R.string.result_priority, String.join(" › ", mine)));
        String[] focus = getResources().getStringArray(R.array.result_focus);
        LinearLayout tabBox = view.findViewById(R.id.tabs);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < wizard.candidates.size(); i++) {
            View tab = inflater.inflate(R.layout.item_result_tab, tabBox, false);
            ((TextView) tab.findViewById(R.id.tvTabTitle)).setText(getString(R.string.result_tab, i + 1));
            ((TextView) tab.findViewById(R.id.tvTabFocus)).setText(focus[i]);
            int index = i;
            tab.setOnClickListener(v -> {
                wizard.selected = index;
                refresh();
            });
            tabs.add(tab);
            tabBox.addView(tab);
        }
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < tabs.size(); i++) tabs.get(i).setActivated(i == wizard.selected);
        Candidate c = wizard.candidates.get(wizard.selected);
        controller.show(c.meetings);
        tvSummary.setText(getString(R.string.result_summary, c.days, Math.round(c.moveMin), c.morningMin / 60.0));
    }
}
