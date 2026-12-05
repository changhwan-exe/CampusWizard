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
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.Candidate;
import com.changhwan.campuswizard.model.Course;
import com.changhwan.campuswizard.model.Criterion;
import com.changhwan.campuswizard.model.Day;
import java.util.ArrayList;
import java.util.List;

// 3단계: 우선순위로 거른 추천 시간표를 탭으로 고르며 큰 시간표로 확인하고, 아래로 스크롤하면 요일별 이동 경로 지도
public class StepResultFragment extends Fragment {
    private WizardViewModel wizard;
    private Campus campus;
    private TimetableController controller;
    private final List<View> tabs = new ArrayList<>();
    private TextView tvSummary;
    private RouteSection route;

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
            view.findViewById(R.id.routeBox).setVisibility(View.GONE);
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

        campus = Campus.load(requireContext());
        route = new RouteSection(view.findViewById(R.id.routeBox), campus);
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < tabs.size(); i++) tabs.get(i).setActivated(i == wizard.selected);
        Candidate c = wizard.candidates.get(wizard.selected);
        controller.show(c.meetings);
        tvSummary.setText(getString(R.string.result_summary, c.days, totalMoveMin(c), c.morningMin / 60.0));

        route.show(c.meetings, null);
    }

    // 아래 구간 목록에 보이는 분(반올림)을 그대로 더한 값이라 요약과 목록이 맞음
    private int totalMoveMin(Candidate c) {
        int total = 0;
        for (Day d : Day.values()) {
            List<Course> today = RouteSection.classesOn(c.meetings, d);
            for (int i = 0; i + 1 < today.size(); i++) {
                total += RouteSection.shownMin(campus.minutes(today.get(i), today.get(i + 1)));
            }
        }
        return total;
    }
}
