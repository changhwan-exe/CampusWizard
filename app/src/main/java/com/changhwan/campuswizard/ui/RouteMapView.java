package com.changhwan.campuswizard.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.CampusMap;
import com.changhwan.campuswizard.model.Course;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 캠퍼스 지도와 하루 이동 경로 (두 손가락 확대, 한 손가락 이동)
public class RouteMapView extends View {
    private static final int ROUTE_MIN_SPAN = 380;   // 경로를 맞출 때 최소 380m 범위는 보여줌
    private static final int COLOR_ROAD_EDGE = 0xFFD9DEE6, COLOR_BUILDING = 0xFFCBD2DB, COLOR_BUILDING_EDGE = 0xFFB3BCC8;
    private static final int COLOR_PITCH = 0xFFD6E8CC, COLOR_GREEN = 0xFFE3EEDC, COLOR_PARKING = 0xFFE9ECF1;
    private static CampusMap map;   // 지도 데이터는 한 번만 읽어서 같이 씀

    private Campus campus;
    private List<Course> today = new ArrayList<>();                 // 그날 수업 (시작 시각 순)
    private Map<String, Integer> colors = new HashMap<>();          // 과목 이름 -> 색

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = new Path();
    private final Path shape = new Path();
    private final float density;
    private int minX, maxX, minY, maxY;
    private float scale, offX, offY;
    private float zoom = 1, panX, panY;   // 확대(1~6배)와 이동. 화면 좌표 = zoom * (전체 캠퍼스를 화면에 맞춘 좌표) + pan
    private float s0, baseX, baseY;       // 전체 캠퍼스를 화면에 맞췄을 때의 비율과 시작 위치
    private boolean framed;               // 처음 화면을 그날 경로에 맞췄는지
    private final RectF chip = new RectF();   // "전체 보기 / 경로 확대" 버튼 자리
    private final ScaleGestureDetector scaler;
    private final GestureDetector mover;

    public RouteMapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        if (map == null) {
            try (InputStream in = getResources().openRawResource(R.raw.campus_map)) {
                map = new CampusMap(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                map = new CampusMap("");   // 못 읽으면 건물 모양 없이 직선으로 그림
            }
        }
        scaler = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                float next = Math.max(1, Math.min(6, zoom * detector.getScaleFactor()));
                // 손가락 사이 지점을 중심으로 확대
                panX = detector.getFocusX() - (detector.getFocusX() - panX) * next / zoom;
                panY = detector.getFocusY() - (detector.getFocusY() - panY) * next / zoom;
                zoom = next;
                clampPan();
                return true;
            }
        });
        scaler.setQuickScaleEnabled(true);   // 두 번 탭한 채로 위아래로 끌면 확대·축소
        mover = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (scaler.isInProgress()) return true;   // 확대·축소 중에는 이동하지 않음
                panX -= dx;
                panY -= dy;
                clampPan();
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                if (!today.isEmpty() && chip.contains(e.getX(), e.getY())) {
                    toggleFocus();
                    return true;
                }
                return false;
            }
        });
    }

    public void setCampus(Campus campus) {
        this.campus = campus;
        fitBounds();
    }

    // 그 요일 수업 목록(시작 시각 순). 건물 표에 없는 건물의 수업은 지도에 그리지 않음
    public void showDay(List<Course> sorted, Map<String, Integer> colors) {
        today = new ArrayList<>();
        for (Course c : sorted) {
            if (campus != null && campus.has(c.building())) today.add(c);
        }
        this.colors = colors;
        fitBounds();
    }

    // 보여줄 범위 = 학교 전체 (지도 파일의 범위, 없으면 건물 위치 전체)
    private void fitBounds() {
        if (campus == null) return;
        if (map.bounds != null) {
            minX = map.bounds[0];
            minY = map.bounds[1];
            maxX = map.bounds[2];
            maxY = map.bounds[3];
        } else {
            minX = minY = Integer.MAX_VALUE;
            maxX = maxY = Integer.MIN_VALUE;
            for (int no : campus.buildings()) {
                minX = Math.min(minX, campus.x(no));
                maxX = Math.max(maxX, campus.x(no));
                minY = Math.min(minY, campus.y(no));
                maxY = Math.max(maxY, campus.y(no));
            }
        }
        framed = false;   // 다음에 그릴 때 그날 경로에 맞춰 확대
        invalidate();
    }

    // 지도가 화면 밖으로 밀려나지 않게
    private void clampPan() {
        panX = Math.max(getWidth() * (1 - zoom), Math.min(0, panX));
        panY = Math.max(getHeight() * (1 - zoom), Math.min(0, panY));
        invalidate();
    }

    // 확대한 상태면 전체 캠퍼스로, 전체 캠퍼스면 그날 경로로
    private void toggleFocus() {
        if (zoom > 1.05f) {
            zoom = 1;
            panX = panY = 0;
        } else {
            frameRoute();
        }
        invalidate();
    }

    // 그날 가는 건물이 화면에 크게 들어오게 확대 (건물이 가까워도 최소 380m 범위)
    private void frameRoute() {
        zoom = 1;
        panX = panY = 0;
        if (today.isEmpty() || s0 <= 0) return;
        float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE;
        for (Course c : today) {
            x0 = Math.min(x0, campus.x(c.building()));
            x1 = Math.max(x1, campus.x(c.building()));
            y0 = Math.min(y0, campus.y(c.building()));
            y1 = Math.max(y1, campus.y(c.building()));
        }
        float w = getWidth(), h = getHeight(), pad = 40 * density;   // 이름표 자리
        float sRoute = Math.min((w - 2 * pad) / Math.max(ROUTE_MIN_SPAN, x1 - x0),
                (h - 2 * pad) / Math.max(ROUTE_MIN_SPAN, y1 - y0));
        zoom = Math.max(1, Math.min(6, sRoute / s0));
        float cx = baseX + ((x0 + x1) / 2 - minX) * s0, cy = baseY + ((y0 + y1) / 2 - minY) * s0;
        panX = w / 2 - zoom * cx;
        panY = h / 2 - zoom * cy;
        clampPan();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        scaler.onTouchEvent(e);
        mover.onTouchEvent(e);
        getParent().requestDisallowInterceptTouchEvent(true);   // 지도 위 터치는 화면 스크롤이 가져가지 않게
        return true;
    }

    private float mapX(float x) {
        return offX + (x - minX) * scale;
    }

    private float mapY(float y) {
        return offY + (y - minY) * scale;
    }

    // 점 목록 {x0,y0,x1,y1,...} 을 화면 좌표 Path 로
    private Path toPath(float[] pts, boolean close) {
        shape.reset();
        shape.moveTo(mapX(pts[0]), mapY(pts[1]));
        for (int k = 2; k < pts.length; k += 2) shape.lineTo(mapX(pts[k]), mapY(pts[k + 1]));
        if (close) shape.close();
        return shape;
    }

    private boolean visits(int no) {
        for (Course c : today) {
            if (c.building() == no) return true;
        }
        return false;
    }

    private float px(int no) {
        return mapX(campus.x(no));
    }

    private float py(int no) {
        return mapY(campus.y(no));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        float d = density;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(getContext().getColor(R.color.bg));
        canvas.drawRoundRect(0, 0, w, h, 16 * d, 16 * d, paint);
        if (campus == null) return;
        canvas.save();
        shape.reset();
        shape.addRoundRect(0, 0, w, h, 16 * d, 16 * d, Path.Direction.CW);
        canvas.clipPath(shape);   // 지도 밖으로 삐져나온 건물·길은 자름

        // 학교 전체를 화면에 맞춘 비율 (가로세로 비율 유지, 가운데 정렬)
        float pad = 12 * d;
        s0 = Math.min((w - 2 * pad) / Math.max(1, maxX - minX), (h - 2 * pad) / Math.max(1, maxY - minY));
        baseX = (w - (maxX - minX) * s0) / 2;
        baseY = (h - (maxY - minY) * s0) / 2;
        if (!framed) {
            framed = true;
            frameRoute();
        }
        scale = s0 * zoom;
        offX = baseX * zoom + panX;
        offY = baseY * zoom + panY;

        // 1) 바탕 지도: 녹지·운동장 -> 길(회색 테두리 + 흰 선) -> 건물 순서로 덮어서 길이 건물 위로 지나가지 않게
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < map.greens.size(); i++) {
            char kind = map.greenKinds.get(i);
            paint.setColor(kind == 'p' ? COLOR_PITCH : kind == 'k' ? COLOR_PARKING : COLOR_GREEN);
            canvas.drawPath(toPath(map.greens.get(i), true), paint);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        for (int pass = 0; pass < 2; pass++) {
            paint.setStrokeWidth((pass == 0 ? 4.2f : 2.4f) * d);
            paint.setColor(pass == 0 ? COLOR_ROAD_EDGE : Color.WHITE);
            for (float[] r : map.roads) canvas.drawPath(toPath(r, false), paint);
            for (float[] r : map.paths) canvas.drawPath(toPath(r, false), paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_BUILDING);
        for (float[] o : map.outlines) canvas.drawPath(toPath(o, true), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1 * d);
        paint.setColor(COLOR_BUILDING_EDGE);
        for (float[] o : map.outlines) canvas.drawPath(toPath(o, true), paint);

        // 호관 번호 (흰 테두리를 둘러 길·건물 위에서도 잘 보이게)
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(10 * d);
        paint.setFakeBoldText(true);
        for (int no : campus.buildings()) {
            if (visits(no)) continue;   // 들르는 건물은 3)에서 그림
            String label = String.valueOf(no);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3 * d);
            paint.setColor(Color.WHITE);
            canvas.drawText(label, px(no), py(no) + 3.5f * d, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(getContext().getColor(R.color.ink2));
            canvas.drawText(label, px(no), py(no) + 3.5f * d, paint);
        }
        paint.setFakeBoldText(false);

        // 지도 데이터 출처 표시 (OpenStreetMap ODbL)
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setTextSize(8.5f * d);
        paint.setColor(getContext().getColor(R.color.sub));
        canvas.drawText(getContext().getString(R.string.map_credit), 8 * d, h - 8 * d, paint);
        paint.setTextAlign(Paint.Align.CENTER);

        if (today.isEmpty()) {
            canvas.restore();
            return;
        }

        // 2) 이동 선: 수업 순서대로
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i + 1 < today.size(); i++) {
            int a = today.get(i).building(), b = today.get(i + 1).building();
            if (a == b) continue;
            float[] route = map.route(a, b);
            if (route == null) route = new float[]{campus.x(a), campus.y(a), campus.x(b), campus.y(b)};   // 길 데이터가 없으면 직선

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3 * d);
            paint.setColor(getContext().getColor(R.color.primary));
            canvas.drawPath(toPath(route, false), paint);

            // 경로 길이의 55% 지점이 있는 구간에 진행 방향 화살표
            float total = 0;
            for (int k = 2; k < route.length; k += 2)
                total += (float) Math.hypot(route[k] - route[k - 2], route[k + 1] - route[k - 1]);
            float walked = 0;
            int seg = 2;
            for (; seg < route.length - 2; seg += 2) {
                float len = (float) Math.hypot(route[seg] - route[seg - 2], route[seg + 1] - route[seg - 1]);
                if (walked + len >= total * 0.55f) break;
                walked += len;
            }
            float x1 = mapX(route[seg - 2]), y1 = mapY(route[seg - 1]);
            float x2 = mapX(route[seg]), y2 = mapY(route[seg + 1]);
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

        // 3) 들르는 건물: 동그라미 + 수업 순서 번호
        LinkedHashMap<Integer, String> orders = new LinkedHashMap<>();
        LinkedHashMap<Integer, Course> firstCourse = new LinkedHashMap<>();
        for (int i = 0; i < today.size(); i++) {
            Course c = today.get(i);
            String prev = orders.get(c.building());
            orders.put(c.building(), prev == null ? String.valueOf(i + 1) : prev + "·" + (i + 1));
            if (!firstCourse.containsKey(c.building())) firstCourse.put(c.building(), c);
        }
        List<float[]> drawn = new ArrayList<>();   // 이미 그린 동그라미 자리 (이름표 겹침 피하기)
        for (int no : orders.keySet()) {
            String label = orders.get(no);
            float x = px(no), y = py(no);
            float r = (label.length() > 1 ? 15 : 12) * d;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(x, y, r + 2 * d, paint);
            paint.setColor(colors.getOrDefault(firstCourse.get(no).name, Color.LTGRAY));
            canvas.drawCircle(x, y, r, paint);

            paint.setColor(getContext().getColor(R.color.ink));
            paint.setTextSize(11 * d);
            paint.setFakeBoldText(true);
            canvas.drawText(label, x, y + 4 * d, paint);

            paint.setTextSize(10 * d);
            // 옆 건물 이름표와 겹치면 아래에
            boolean near = false;
            for (float[] c : drawn) near |= Math.hypot(c[0] - x, c[1] - y) < 45 * d;
            canvas.drawText(getContext().getString(R.string.building_label, no), x, near ? y + r + 14 * d : y - r - 5 * d, paint);
            drawn.add(new float[]{x, y});
            paint.setFakeBoldText(false);
        }

        // 전체 캠퍼스 <-> 오늘 경로 전환 버튼
        String chipText = getContext().getString(zoom > 1.05f ? R.string.map_full : R.string.map_zoom_route);
        paint.setTextSize(11 * d);
        paint.setFakeBoldText(true);
        float cw = paint.measureText(chipText) + 22 * d, ch = 28 * d;
        chip.set(w - cw - 10 * d, 10 * d, w - 10 * d, 10 * d + ch);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        canvas.drawRoundRect(chip, ch / 2, ch / 2, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1 * d);
        paint.setColor(getContext().getColor(R.color.line));
        canvas.drawRoundRect(chip, ch / 2, ch / 2, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(getContext().getColor(R.color.primary));
        canvas.drawText(chipText, chip.centerX(), chip.centerY() + 4 * d, paint);
        paint.setFakeBoldText(false);
        canvas.restore();
    }
}
