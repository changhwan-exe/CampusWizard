package com.changhwan.campuswizard.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.Course;
import com.changhwan.campuswizard.model.Day;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// view_route.xml 을 채움: 요일 칩을 누르면 그 요일의 이동 경로 지도와 구간별 이동 목록이 바뀜 (메인과 3단계 결과가 함께 씀)
public class RouteSection {
    private final Context context;
    private final Campus campus;
    private final RouteMapView map;
    private final LinearLayout routeList;
    private final List<TextView> dayChips = new ArrayList<>();   // Day 순서
    private List<Course> meetings = new ArrayList<>();
    private Day day;   // 지금 보여 주는 요일

    public RouteSection(View root, Campus campus) {
        this.context = root.getContext();
        this.campus = campus;
        map = root.findViewById(R.id.mapRoute);
        map.setCampus(campus);
        routeList = root.findViewById(R.id.routeList);
        LinearLayout chipBox = root.findViewById(R.id.dayChips);
        LayoutInflater inflater = LayoutInflater.from(context);
        for (Day d : Day.values()) {
            TextView chip = (TextView) inflater.inflate(R.layout.item_day_chip, chipBox, false);
            chip.setText(d.label);
            chip.setOnClickListener(v -> showDay(d));
            dayChips.add(chip);
            chipBox.addView(chip);
        }
    }

    // 수업 없는 요일은 못 누름. 보던 요일이 비면 preferred(수업 있을 때), 아니면 수업이 가장 많은 요일로
    public void show(List<Course> meetings, Day preferred) {
        this.meetings = meetings;
        Day best = null;
        int bestCount = 0;
        for (Day d : Day.values()) {
            int count = classesOn(meetings, d).size();
            dayChips.get(d.ordinal()).setEnabled(count > 0);
            dayChips.get(d.ordinal()).setAlpha(count > 0 ? 1f : 0.35f);
            if (count > bestCount) {
                bestCount = count;
                best = d;
            }
        }
        if (preferred != null && !classesOn(meetings, preferred).isEmpty()) best = preferred;
        if (day == null || classesOn(meetings, day).isEmpty() || preferred != null) day = best;
        showDay(day);
    }

    // 그 요일 수업을 시작 시각 순으로
    public static List<Course> classesOn(List<Course> meetings, Day d) {
        List<Course> list = new ArrayList<>();
        for (Course m : meetings) {
            if (m.day == d) list.add(m);
        }
        list.sort(Comparator.comparingInt(m -> m.startMin));
        return list;
    }

    // 0 이면 이동 없음, 그 밖에는 최소 1분. 요약과 구간 목록이 같은 값을 쓰도록 한 곳에서 반올림
    public static int shownMin(double min) {
        return min > 0 ? (int) Math.max(1, Math.round(min)) : 0;
    }

    // 아래 구간 목록에 보이는 분(반올림)을 그대로 더한 값이라 요약과 목록이 맞음
    public static int totalMoveMin(List<Course> meetings, Campus campus) {
        int total = 0;
        for (Day d : Day.values()) {
            List<Course> today = classesOn(meetings, d);
            for (int i = 0; i + 1 < today.size(); i++) {
                total += shownMin(campus.minutes(today.get(i), today.get(i + 1)));
            }
        }
        return total;
    }

    // 고른 요일의 지도와 구간별 이동 목록
    private void showDay(Day d) {
        day = d;
        for (Day x : Day.values()) dayChips.get(x.ordinal()).setActivated(x == d);
        List<Course> today = classesOn(meetings, d);
        map.showDay(today, TimetableController.colorsOf(meetings));

        routeList.removeAllViews();
        if (today.size() < 2) {
            TextView tv = new TextView(context);
            tv.setText(today.isEmpty() ? R.string.route_none : R.string.route_single);
            tv.setTextColor(context.getColor(R.color.ink2));
            tv.setTextSize(15);
            tv.setPadding(0, (int) (16 * context.getResources().getDisplayMetrics().density), 0, 0);
            routeList.addView(tv);
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(context);
        for (int i = 0; i + 1 < today.size(); i++) {
            Course a = today.get(i), b = today.get(i + 1);
            View row = inflater.inflate(R.layout.item_route, routeList, false);
            ((TextView) row.findViewById(R.id.tvOrder)).setText(String.valueOf(i + 1));
            ((TextView) row.findViewById(R.id.tvPath)).setText(context.getString(R.string.route_path, a.room, b.room));

            List<String> parts = new ArrayList<>();
            if (!campus.has(a.building()) || !campus.has(b.building())) {
                parts.add(context.getString(R.string.route_unknown));
            } else {
                parts.add(a.building() == b.building() ? context.getString(R.string.route_same_building)
                        : context.getString(R.string.route_walk, campus.meters(a.building(), b.building())));
                int min = shownMin(campus.minutes(a, b));
                if (min > 0) parts.add(context.getString(R.string.route_minutes, min));
            }
            int gap = b.startMin - a.endMin;
            parts.add(gap <= 0 ? context.getString(R.string.route_back_to_back) : context.getString(R.string.route_gap, gap));
            ((TextView) row.findViewById(R.id.tvDetail)).setText(String.join(" · ", parts));
            routeList.addView(row);
        }
    }
}
