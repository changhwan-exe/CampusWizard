package com.changhwan.campuswizard.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Course;
import com.changhwan.campuswizard.model.Day;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// view_timetable.xml 의 요일 열에 item_course.xml 블록을 채움
// 열은 weightSum=보이는 시간(분), 블록과 빈칸의 layout_weight 를 분 수로 주면 위치와 길이가 정해짐
// 요일 글자·시간 행·요일 열도 여기서 만들어서, 보이는 시간 범위와 요일 목록이 이 파일 한 곳에서만 정해짐
public class TimetableController {
    private static final int FIRST_MIN = 9 * 60, LAST_MIN = 18 * 60;
    private static final int[] PASTEL = {
            0xFFFFD9D9, 0xFFFFE8C7, 0xFFFFF5BF, 0xFFD6F2D3, 0xFFCDEBF7, 0xFFDAD9FF, 0xFFF3D6F5};

    private final View root;
    private final LayoutInflater inflater;
    private final LinearLayout[] columns = new LinearLayout[Day.values().length];   // Day 순서

    public TimetableController(View root) {
        this.root = root;
        this.inflater = LayoutInflater.from(root.getContext());
        build();
    }

    private void build() {
        LinearLayout header = root.findViewById(R.id.dayHeader);
        LinearLayout columnBox = root.findViewById(R.id.columns);
        for (Day day : Day.values()) {
            TextView head = (TextView) inflater.inflate(R.layout.item_day_head, header, false);
            head.setText(day.label);
            header.addView(head);

            LinearLayout column = (LinearLayout) inflater.inflate(R.layout.item_day_col, columnBox, false);
            column.setWeightSum(LAST_MIN - FIRST_MIN);
            columnBox.addView(column);
            columns[day.ordinal()] = column;
        }
        LinearLayout hours = root.findViewById(R.id.hours);
        for (int h = FIRST_MIN / 60; h < LAST_MIN / 60; h++) {
            TextView row = (TextView) inflater.inflate(R.layout.item_hour, hours, false);
            row.setText(String.valueOf(h));
            hours.addView(row);
        }
    }

    // 그 요일 열을 연보라로 (null 이면 강조 없음)
    public void highlight(Day today) {
        for (Day d : Day.values()) columns[d.ordinal()].setActivated(d == today);
    }

    // 과목마다 색 하나 (시간표와 지도가 같은 색을 씀)
    public static Map<String, Integer> colorsOf(List<Course> courses) {
        Map<String, Integer> colors = new HashMap<>();
        for (Course c : courses) {
            if (!colors.containsKey(c.name)) colors.put(c.name, PASTEL[colors.size() % PASTEL.length]);
        }
        return colors;
    }

    public void show(List<Course> courses) {
        Map<String, Integer> colors = colorsOf(courses);
        for (Day day : Day.values()) {
            LinearLayout column = columns[day.ordinal()];
            column.removeAllViews();
            List<Course> today = new ArrayList<>();
            for (Course c : courses) {
                if (c.day == day && c.startMin >= FIRST_MIN && c.endMin <= LAST_MIN) today.add(c);
            }
            today.sort(Comparator.comparingInt(c -> c.startMin));

            int cursor = FIRST_MIN;
            for (Course c : today) {
                // shortcut: 같은 요일에 시간이 겹치는 수업은 건너뜀, 겹침을 보여 주려면 열을 나눠야 함
                if (c.startMin < cursor) continue;
                if (c.startMin > cursor) column.addView(gap(c.startMin - cursor));
                column.addView(block(column, c, colors.get(c.name)));
                cursor = c.endMin;
            }
        }
    }

    private View gap(int minutes) {
        View v = new View(root.getContext());
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, minutes));
        return v;
    }

    private View block(LinearLayout column, Course c, int color) {
        View v = inflater.inflate(R.layout.item_course, column, false);
        ((LinearLayout.LayoutParams) v.getLayoutParams()).weight = c.endMin - c.startMin;
        ((TextView) v.findViewById(R.id.tvName)).setText(c.name);
        ((TextView) v.findViewById(R.id.tvRoom)).setText(c.room);
        v.getBackground().mutate().setTint(color);
        return v;
    }
}
