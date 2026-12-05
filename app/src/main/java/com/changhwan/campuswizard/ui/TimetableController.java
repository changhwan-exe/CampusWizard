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
// 열은 weightSum=540(분), 블록과 빈칸의 layout_weight 를 분 수로 주면 위치와 길이가 정해짐
public class TimetableController {
    private static final int FIRST_MIN = 9 * 60, LAST_MIN = 18 * 60;
    private static final int[] COLUMN_IDS = {R.id.colMon, R.id.colTue, R.id.colWed, R.id.colThu, R.id.colFri};
    private static final int[] PASTEL = {
            0xFFFFD9D9, 0xFFFFE8C7, 0xFFFFF5BF, 0xFFD6F2D3, 0xFFCDEBF7, 0xFFDAD9FF, 0xFFF3D6F5};

    private final View root;
    private final LayoutInflater inflater;

    public TimetableController(View root) {
        this.root = root;
        this.inflater = LayoutInflater.from(root.getContext());
    }

    public void show(List<Course> courses) {
        Map<String, Integer> colors = new HashMap<>();   // 과목마다 색 하나
        for (Course c : courses) {
            if (!colors.containsKey(c.name)) colors.put(c.name, PASTEL[colors.size() % PASTEL.length]);
        }
        for (Day day : Day.values()) {
            LinearLayout column = root.findViewById(COLUMN_IDS[day.ordinal()]);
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
