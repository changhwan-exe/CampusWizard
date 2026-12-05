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
import java.util.Comparator;
import java.util.List;

// 3단계: 우선순위로 거른 추천 시간표를 탭으로 고르며 큰 시간표로 확인하고, 아래로 스크롤하면 요일별 이동 경로 지도
public class StepResultFragment extends Fragment {
    private WizardViewModel wizard;
    private Campus campus;
    private TimetableController controller;
    private final List<View> tabs = new ArrayList<>();
    private final List<TextView> dayChips = new ArrayList<>();   // Day 순서
    private TextView tvSummary;
    private RouteMapView map;
    private LinearLayout routeList;
    private Day day;   // 지도에 보여 주는 요일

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
        map = view.findViewById(R.id.mapRoute);
        map.setCampus(campus);
        routeList = view.findViewById(R.id.routeList);
        LinearLayout chipBox = view.findViewById(R.id.dayChips);
        for (Day d : Day.values()) {
            TextView chip = (TextView) inflater.inflate(R.layout.item_day_chip, chipBox, false);
            chip.setText(d.label);
            chip.setOnClickListener(v -> showDay(d));
            dayChips.add(chip);
            chipBox.addView(chip);
        }
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < tabs.size(); i++) tabs.get(i).setActivated(i == wizard.selected);
        Candidate c = wizard.candidates.get(wizard.selected);
        controller.show(c.meetings);
        tvSummary.setText(getString(R.string.result_summary, c.days, Math.round(c.moveMin), c.morningMin / 60.0));

        // 수업 없는 요일은 못 누름. 고르던 요일이 비면 수업이 가장 많은 요일로
        Day best = null;
        int bestCount = 0;
        for (Day d : Day.values()) {
            int count = classesOn(c, d).size();
            dayChips.get(d.ordinal()).setEnabled(count > 0);
            dayChips.get(d.ordinal()).setAlpha(count > 0 ? 1f : 0.35f);
            if (count > bestCount) {
                bestCount = count;
                best = d;
            }
        }
        if (day == null || classesOn(c, day).isEmpty()) day = best;
        showDay(day);
    }

    private static List<Course> classesOn(Candidate c, Day d) {
        List<Course> list = new ArrayList<>();
        for (Course m : c.meetings) {
            if (m.day == d) list.add(m);
        }
        list.sort(Comparator.comparingInt(m -> m.startMin));
        return list;
    }

    // 고른 요일의 지도와 구간별 이동 목록
    private void showDay(Day d) {
        day = d;
        for (Day x : Day.values()) dayChips.get(x.ordinal()).setActivated(x == d);
        Candidate c = wizard.candidates.get(wizard.selected);
        List<Course> today = classesOn(c, d);
        map.showDay(today, TimetableController.colorsOf(c.meetings));

        routeList.removeAllViews();
        if (today.size() < 2) {
            TextView tv = new TextView(requireContext());
            tv.setText(today.isEmpty() ? R.string.route_none : R.string.route_single);
            tv.setTextColor(requireContext().getColor(R.color.ink2));
            tv.setTextSize(15);
            tv.setPadding(0, (int) (16 * getResources().getDisplayMetrics().density), 0, 0);
            routeList.addView(tv);
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i + 1 < today.size(); i++) {
            Course a = today.get(i), b = today.get(i + 1);
            View row = inflater.inflate(R.layout.item_route, routeList, false);
            ((TextView) row.findViewById(R.id.tvOrder)).setText(String.valueOf(i + 1));
            ((TextView) row.findViewById(R.id.tvPath)).setText(getString(R.string.route_path, a.room, b.room));

            List<String> parts = new ArrayList<>();
            if (!campus.has(a.building()) || !campus.has(b.building())) {
                parts.add(getString(R.string.route_unknown));
            } else {
                parts.add(a.building() == b.building() ? getString(R.string.route_same_building)
                        : getString(R.string.route_walk, campus.meters(a.building(), b.building())));
                double min = campus.minutes(a, b);
                if (min > 0) parts.add(getString(R.string.route_minutes, (int) Math.max(1, Math.round(min))));
            }
            int gap = b.startMin - a.endMin;
            parts.add(gap <= 0 ? getString(R.string.route_back_to_back) : getString(R.string.route_gap, gap));
            ((TextView) row.findViewById(R.id.tvDetail)).setText(String.join(" · ", parts));
            routeList.addView(row);
        }
    }
}
