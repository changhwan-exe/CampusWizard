package com.changhwan.campuswizard.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.GridView;
import android.widget.ListAdapter;

// 스크롤 안에서 모든 칸을 펼치는 GridView
// 기본 GridView 는 첫 칸 높이로 전체를 어림해서 행 높이가 다르면 아래가 잘림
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
