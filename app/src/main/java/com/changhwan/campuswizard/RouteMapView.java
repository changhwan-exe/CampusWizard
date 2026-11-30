package com.changhwan.campuswizard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.LinkedHashMap;

// 캠퍼스 미니 지도: 모든 건물을 점으로 찍고, 고른 요일의 수업 순서대로 선을 그음
// 쉬는 시간 10분 안에 못 가는 구간은 빨간 선
public class RouteMapView extends View {
    Campus campus;
    ArrayList<Section> today = new ArrayList<>();
    String[] bgColors, textColors;

    Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    Path arrow = new Path();
    float density;
    int minX, maxX, minY, maxY;
    float scale, offX, offY;

    public RouteMapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        bgColors = getResources().getStringArray(R.array.course_colors);
        textColors = getResources().getStringArray(R.array.course_text_colors);
    }

    void setCampus(Campus campus) {
        this.campus = campus;
        minX = minY = Integer.MAX_VALUE;
        maxX = maxY = Integer.MIN_VALUE;
        for (int no : campus.numbers) {
            minX = Math.min(minX, campus.bx[no]);
            maxX = Math.max(maxX, campus.bx[no]);
            minY = Math.min(minY, campus.by[no]);
            maxY = Math.max(maxY, campus.by[no]);
        }
        invalidate();
    }

    // 그 요일 수업 목록 (시작 교시 순서)
    void showDay(ArrayList<Section> sections) {
        today = sections;
        invalidate();
    }

    // 오늘 수업이 있는 건물인지
    boolean visits(int no) {
        for (Section s : today) {
            if (s.building == no) return true;
        }
        return false;
    }

    float px(int no) {
        return offX + (campus.bx[no] - minX) * scale;
    }

    float py(int no) {
        return offY + (campus.by[no] - minY) * scale;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        float d = density;

        // 지도 바탕
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(getContext().getColor(R.color.bg));
        canvas.drawRoundRect(0, 0, w, h, 16 * d, 16 * d, paint);
        if (campus == null) return;

        // 좌표 -> 화면 비율 맞추기 (가로세로 비율 유지, 가운데 정렬)
        float pad = 30 * d;
        scale = Math.min((w - 2 * pad) / Math.max(1, maxX - minX),
                (h - 2 * pad) / Math.max(1, maxY - minY));
        offX = (w - (maxX - minX) * scale) / 2;
        offY = (h - (maxY - minY) * scale) / 2;

        // 1) 모든 건물: 회색 점 + 호관 번호
        paint.setTextAlign(Paint.Align.CENTER);
        for (int no : campus.numbers) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor("#FFD1D6DB"));
            canvas.drawCircle(px(no), py(no), 4 * d, paint);
            if (visits(no)) continue;   // 오늘 들르는 건물은 3)에서 큰 동그라미와 "N호관"으로 그림
            paint.setColor(getContext().getColor(R.color.sub));
            paint.setTextSize(9 * d);
            canvas.drawText(String.valueOf(no), px(no), py(no) + 14 * d, paint);
        }

        if (today.isEmpty()) {
            paint.setColor(getContext().getColor(R.color.sub));
            paint.setTextSize(13 * d);
            canvas.drawText("이 날은 수업이 없어요", w / 2, h / 2, paint);
            return;
        }

        // 2) 이동 선: 수업 순서대로, 빠듯한 구간은 빨간색
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i + 1 < today.size(); i++) {
            Section a = today.get(i), b = today.get(i + 1);
            if (a.building == b.building) continue;
            int color = getContext().getColor(campus.tooFar(a, b) ? R.color.warn : R.color.primary);
            float x1 = px(a.building), y1 = py(a.building);
            float x2 = px(b.building), y2 = py(b.building);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3 * d);
            paint.setColor(color);
            canvas.drawLine(x1, y1, x2, y2, paint);

            // 선 가운데쯤에 진행 방향 화살표
            double angle = Math.atan2(y2 - y1, x2 - x1);
            float mx = x1 + (x2 - x1) * 0.55f, my = y1 + (y2 - y1) * 0.55f;
            float len = 9 * d;
            arrow.reset();
            arrow.moveTo(mx + (float) Math.cos(angle) * len * 0.6f, my + (float) Math.sin(angle) * len * 0.6f);
            arrow.lineTo(mx + (float) Math.cos(angle + 2.5) * len, my + (float) Math.sin(angle + 2.5) * len);
            arrow.lineTo(mx + (float) Math.cos(angle - 2.5) * len, my + (float) Math.sin(angle - 2.5) * len);
            arrow.close();
            paint.setStyle(Paint.Style.FILL);
            canvas.drawPath(arrow, paint);
        }

        // 3) 들르는 건물: 과목 색 동그라미 + 수업 순서 번호 (같은 건물 두 번이면 "1·3")
        LinkedHashMap<Integer, String> orders = new LinkedHashMap<>();
        LinkedHashMap<Integer, Section> firstSection = new LinkedHashMap<>();
        for (int i = 0; i < today.size(); i++) {
            Section s = today.get(i);
            String prev = orders.get(s.building);
            orders.put(s.building, prev == null ? String.valueOf(i + 1) : prev + "·" + (i + 1));
            if (!firstSection.containsKey(s.building)) firstSection.put(s.building, s);
        }
        for (int no : orders.keySet()) {
            Section s = firstSection.get(no);
            String label = orders.get(no);
            float x = px(no), y = py(no);
            float r = (label.length() > 1 ? 15 : 12) * d;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(x, y, r + 2 * d, paint);
            paint.setColor(Color.parseColor(bgColors[s.group % bgColors.length]));
            canvas.drawCircle(x, y, r, paint);

            paint.setColor(Color.parseColor(textColors[s.group % textColors.length]));
            paint.setTextSize(11 * d);
            paint.setFakeBoldText(true);
            canvas.drawText(label, x, y + 4 * d, paint);

            // 건물 이름표
            paint.setColor(getContext().getColor(R.color.ink));
            paint.setTextSize(10 * d);
            canvas.drawText(no + "호관", x, y - r - 5 * d, paint);
            paint.setFakeBoldText(false);
        }
    }
}
