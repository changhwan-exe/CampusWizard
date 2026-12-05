package com.changhwan.campuswizard.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Course;
import com.changhwan.campuswizard.model.Day;
import java.util.Collections;
import java.util.List;
import java.util.Map;

// 목록 행에 쓰는 작은 주간 시간표: 요일 열마다 수업을 색 사각형으로만 그림 (큰 시간표와 같은 색·시간 범위)
public class MiniTimetableView extends View {
    private final Paint paint = new Paint();
    private final int background = getContext().getColor(R.color.field);
    private List<Course> courses = Collections.emptyList();
    private Map<String, Integer> colors = Collections.emptyMap();

    public MiniTimetableView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void show(List<Course> courses) {
        this.courses = courses;
        this.colors = TimetableController.colorsOf(courses);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        paint.setColor(background);
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
        float colWidth = getWidth() / (float) Day.values().length;
        float span = TimetableController.LAST_MIN - TimetableController.FIRST_MIN;
        for (Course c : courses) {
            if (c.startMin < TimetableController.FIRST_MIN || c.endMin > TimetableController.LAST_MIN) continue;
            float left = c.day.ordinal() * colWidth + 1;
            float top = (c.startMin - TimetableController.FIRST_MIN) / span * getHeight();
            float bottom = (c.endMin - TimetableController.FIRST_MIN) / span * getHeight();
            paint.setColor(colors.get(c.name));
            canvas.drawRect(left, top, left + colWidth - 2, bottom - 1, paint);
        }
    }
}
