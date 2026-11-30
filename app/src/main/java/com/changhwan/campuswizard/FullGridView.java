package com.changhwan.campuswizard;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.GridView;
import android.widget.ListAdapter;

// 스크롤 화면 안에서도 모든 칸을 다 펼쳐 보여주는 시간표 GridView
// 기본 GridView 는 첫 칸 높이로 전체 높이를 어림하기 때문에,
// 요일 줄(32dp)과 교시 칸(52dp) 높이가 다른 시간표는 아래가 잘림 -> 높이를 직접 계산
public class FullGridView extends GridView {

    public FullGridView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        ListAdapter adapter = getAdapter();
        int height;
        if (adapter instanceof CellAdapter) {
            // 요일 줄 1개 + 교시 9줄
            height = Ui.dp(getContext(), CellAdapter.HEADER_DP)
                    + (CellAdapter.ROWS - 1) * Ui.dp(getContext(), CellAdapter.ROW_DP)
                    + getPaddingTop() + getPaddingBottom();
        } else {
            height = Integer.MAX_VALUE >> 2;
        }
        int mode = (adapter instanceof CellAdapter) ? MeasureSpec.EXACTLY : MeasureSpec.AT_MOST;
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, mode));
    }
}
