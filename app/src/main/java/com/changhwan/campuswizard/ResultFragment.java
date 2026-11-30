package com.changhwan.campuswizard;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import java.util.ArrayList;

// 결과 한 페이지: 요약 카드 + 블록 시간표 + 요일별 동선 지도
public class ResultFragment extends Fragment {

    static final int[] DAY_IDS = {R.id.rbMon, R.id.rbTue, R.id.rbWed, R.id.rbThu, R.id.rbFri};

    Combination c;
    Campus campus;
    RouteMapView mapRoute;
    LinearLayout layoutRouteList;

    static ResultFragment newInstance(int position) {
        ResultFragment fragment = new ResultFragment();
        Bundle args = new Bundle();
        args.putInt("position", position);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_result, container, false);
        ResultActivity activity = (ResultActivity) getActivity();
        if (activity == null || activity.results == null || getArguments() == null) return view;

        int position = getArguments().getInt("position");
        if (position >= activity.results.size()) return view;
        c = activity.results.get(position);
        campus = activity.campus;

        // 1) 요약 카드
        TextView tvRank = view.findViewById(R.id.tvRank);
        TextView tvTotal = view.findViewById(R.id.tvTotal);
        TextView tvVerdict = view.findViewById(R.id.tvVerdict);
        TextView tvMoveTime = view.findViewById(R.id.tvMoveTime);
        TextView tvDays = view.findViewById(R.id.tvDays);
        TextView tvStairs = view.findViewById(R.id.tvStairs);
        TextView tvRush = view.findViewById(R.id.tvRush);

        if (position == 0) {
            tvRank.setText("1위 추천");
        } else {
            tvRank.setText((position + 1) + "위");
            tvRank.setBackgroundTintList(ColorStateList.valueOf(requireContext().getColor(R.color.primary_soft)));
            tvRank.setTextColor(requireContext().getColor(R.color.primary));
        }
        tvTotal.setText("전체 " + activity.results.size() + "개 중");
        tvVerdict.setText(verdict(c, activity.priority));
        tvMoveTime.setText(c.totalMinutes + "분");
        tvDays.setText(c.classDays + "일");
        tvStairs.setText(c.stairFloors + "층");
        tvRush.setText(c.rushCount + "곳");
        if (c.rushCount > 0) {
            tvRush.setTextColor(requireContext().getColor(R.color.warn));
            tvVerdict.setTextColor(requireContext().getColor(R.color.warn));
        }

        // 2) 시간표: 왼쪽 교시 칸 + GridView 블록
        LinearLayout layoutTimes = view.findViewById(R.id.layoutTimes);
        addTimeLabels(layoutTimes);
        GridView gvTimetable = view.findViewById(R.id.gvTimetable);
        gvTimetable.setAdapter(new CellAdapter(requireContext(), c, activity.freeDays));

        // 3) 동선: 요일 고르기 (수업 없는 요일은 못 누름)
        mapRoute = view.findViewById(R.id.mapRoute);
        layoutRouteList = view.findViewById(R.id.layoutRouteList);
        mapRoute.setCampus(campus);

        RadioGroup rgDay = view.findViewById(R.id.rgDay);
        int bestDay = -1, bestCount = 0;
        for (int d = 0; d < 5; d++) {
            int count = c.sectionsOn(d).size();
            RadioButton rb = view.findViewById(DAY_IDS[d]);
            rb.setEnabled(count > 0);
            if (count > bestCount) {   // 수업이 가장 많은 요일을 처음에 보여줌
                bestCount = count;
                bestDay = d;
            }
        }
        rgDay.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                for (int d = 0; d < 5; d++) {
                    if (DAY_IDS[d] == checkedId) showDay(d);
                }
            }
        });
        if (bestDay >= 0) rgDay.check(DAY_IDS[bestDay]);
        return view;
    }

    // 요약 한 줄: 빠듯한 이동이 있으면 경고, 아니면 고른 우선순위에 맞는 장점
    String verdict(Combination c, int priority) {
        if (c.rushCount > 0) {
            return "쉬는 시간 10분 안에 가기 빠듯한 이동이 " + c.rushCount + "곳 있어요";
        }
        if (priority == 1) {
            return "일주일에 " + c.classDays + "일만 학교에 가요";
        }
        if (priority == 2) {
            return "가장 이른 수업도 " + c.firstPeriod + "교시(" + Section.periodStart(c.firstPeriod) + ") 시작이에요";
        }
        if (c.totalMinutes == 0) {
            return "같은 날 강의실을 옮길 일이 없어요";
        }
        // ⁠ : 숫자와 단위 사이에서 줄이 바뀌지 않게
        String text = "일주일 강의실 이동 " + c.totalDistance + "⁠m, 약 "
                + c.totalMinutes + "⁠분이에요";
        if (c.stairFloors == 0) text += "\n계단 오를 일도 없어요";
        return text;
    }

    // 시간표 왼쪽 교시 · 시각 칸 (GridView 행 높이와 똑같이 맞춤)
    void addTimeLabels(LinearLayout layoutTimes) {
        layoutTimes.addView(new View(getContext()),
                new LinearLayout.LayoutParams(1, Ui.dp(requireContext(), CellAdapter.HEADER_DP)));
        for (int p = 1; p <= 9; p++) {
            TextView tv = new TextView(getContext());
            tv.setText(p + "\n" + (p + 8) + "시");
            tv.setTextSize(10);
            tv.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
            tv.setPadding(0, Ui.dp(requireContext(), 4), 0, 0);
            tv.setTextColor(requireContext().getColor(R.color.sub));
            tv.setLineSpacing(0, 1.1f);
            layoutTimes.addView(tv, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(requireContext(), CellAdapter.ROW_DP)));
        }
    }

    // 고른 요일의 지도와 구간별 이동 목록 보여주기
    void showDay(int day) {
        ArrayList<Section> today = c.sectionsOn(day);
        mapRoute.showDay(today);
        layoutRouteList.removeAllViews();

        if (today.size() < 2) {
            TextView tv = new TextView(getContext());
            tv.setText(today.isEmpty() ? "이 날은 수업이 없어요"
                    : "이 날은 수업이 하나라서 옮겨 다닐 일이 없어요");
            tv.setTextColor(requireContext().getColor(R.color.sub));
            tv.setTextSize(13);
            tv.setPadding(0, Ui.dp(requireContext(), 12), 0, 0);
            layoutRouteList.addView(tv);
            return;
        }

        for (int i = 0; i + 1 < today.size(); i++) {
            Section a = today.get(i), b = today.get(i + 1);
            int m = campus.distance(a.building, b.building);
            // 걷기 + 층 이동. 요약 카드(주간 합계)와 같은 반올림을 써서 숫자가 어긋나지 않게 함
            double exact = campus.moveMinutes(a, b);
            int minutes = exact > 0 ? (int) Math.max(1, Math.round(exact)) : 0;
            String climb = campus.climbText(a, b);                      // "6층까지 엘리베이터"
            int gap = b.start - a.end - 1;   // 사이에 비는 교시 수

            View row = View.inflate(getContext(), R.layout.item_route, null);
            TextView tvOrder = row.findViewById(R.id.tvOrder);
            TextView tvPath = row.findViewById(R.id.tvPath);
            TextView tvDetail = row.findViewById(R.id.tvDetail);
            TextView tvBadge = row.findViewById(R.id.tvBadge);

            tvOrder.setText(String.valueOf(i + 1));
            String breakText = gap == 0 ? "쉬는 시간 10분" : "사이 공강 " + gap + "시간";
            tvPath.setText(a.roomText() + " → " + b.roomText());
            String detail = (a.building == b.building) ? "같은 건물" : m + "m 걷기";
            if (!climb.isEmpty()) detail += " · " + climb;
            if (minutes > 0) detail += " · 약 " + minutes + "분";
            tvDetail.setText(detail + "\n" + breakText);

            int fg, bg;
            if (campus.tooFar(a, b)) {
                tvBadge.setText("빠듯해요");
                fg = R.color.warn;
                bg = R.color.warn_soft;
            } else {
                tvBadge.setText(gap > 0 ? "여유" : "충분해요");
                fg = R.color.good;
                bg = R.color.good_soft;
            }
            tvBadge.setTextColor(requireContext().getColor(fg));
            tvBadge.setBackgroundTintList(ColorStateList.valueOf(requireContext().getColor(bg)));
            tvBadge.setTypeface(null, Typeface.BOLD);

            if (i > 0) {   // 구간 사이 구분선
                View divider = new View(getContext());
                divider.setBackgroundColor(requireContext().getColor(R.color.line));
                layoutRouteList.addView(divider, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1));
            }
            layoutRouteList.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }
}
