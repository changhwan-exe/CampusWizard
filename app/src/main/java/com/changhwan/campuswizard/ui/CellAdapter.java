package com.changhwan.campuswizard.ui;

import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Combination;
import com.changhwan.campuswizard.model.Section;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.TextView;

// GridView 시간표 어댑터: 5열(월~금) x 10행(요일 줄 + 1~9교시)
// 같은 분반이 들어간 칸은 위아래 모서리만 둥글게 칠해서 하나의 블록처럼 보이게 함
public class CellAdapter extends BaseAdapter {
    static final int COLUMNS = 5;
    static final int ROWS = 10;
    static final int HEADER_DP = 32;   // 요일 줄 높이
    static final int ROW_DP = 52;      // 교시 한 칸 높이

    Context context;
    Combination combination;
    boolean[] freeDays;
    String[] bgColors, textColors;
    int headerHeight, rowHeight, radius, gap;
    int ink, sub;

    CellAdapter(Context context, Combination combination, boolean[] freeDays) {
        this.context = context;
        this.combination = combination;
        this.freeDays = freeDays;
        bgColors = context.getResources().getStringArray(R.array.course_colors);
        textColors = context.getResources().getStringArray(R.array.course_text_colors);
        headerHeight = Ui.dp(context, HEADER_DP);
        rowHeight = Ui.dp(context, ROW_DP);
        radius = Ui.dp(context, 10);
        gap = Ui.dp(context, 2);
        ink = context.getColor(R.color.ink);
        sub = context.getColor(R.color.sub);
    }

    @Override
    public int getCount() {
        return COLUMNS * ROWS;
    }

    @Override
    public Object getItem(int position) {
        return null;
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = View.inflate(context, R.layout.item_cell, null);
        }
        TextView tvCell = (TextView) convertView;
        int row = position / COLUMNS;      // 0 = 요일 줄, 1~9 = 교시
        int col = position % COLUMNS;      // 0~4 = 월~금

        tvCell.setLayoutParams(new AbsListView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, row == 0 ? headerHeight : rowHeight));
        tvCell.setText("");
        tvCell.setTypeface(null, Typeface.NORMAL);
        tvCell.setTextSize(11);
        tvCell.setTextColor(ink);

        // 요일 줄: 쉬는 요일은 흐리게
        if (row == 0) {
            tvCell.setBackgroundResource(R.drawable.bg_cell_header);
            tvCell.setText(freeDays[col] ? Section.DAYS.charAt(col) + " 공강"
                    : String.valueOf(Section.DAYS.charAt(col)));
            tvCell.setTypeface(null, Typeface.BOLD);
            tvCell.setTextSize(freeDays[col] ? 11 : 13);
            tvCell.setTextColor(freeDays[col] ? sub : ink);
            return tvCell;
        }

        Section s = combination.find(col, row);
        if (s == null) {
            tvCell.setBackgroundResource(R.drawable.bg_cell_empty);
            return tvCell;
        }

        // 분반 블록: 첫 칸은 위 모서리, 마지막 칸은 아래 모서리만 둥글게
        boolean first = (row == s.start);
        boolean last = (row == s.end);
        float top = first ? radius : 0;
        float bottom = last ? radius : 0;
        GradientDrawable block = new GradientDrawable();
        block.setColor(Color.parseColor(bgColors[s.group % bgColors.length]));
        block.setCornerRadii(new float[]{top, top, top, top, bottom, bottom, bottom, bottom});
        tvCell.setBackground(new InsetDrawable(block, gap, first ? gap : 0, gap, last ? gap : 0));
        tvCell.setTextColor(Color.parseColor(textColors[s.group % textColors.length]));

        int offset = row - s.start;
        boolean twoPeriods = (s.end - s.start == 1);
        if (offset == 0) {
            tvCell.setText(s.name);
            tvCell.setTypeface(null, Typeface.BOLD);
        } else if (offset == 1 && twoPeriods) {
            tvCell.setText(s.roomText() + "\n" + s.floor + "층");
            tvCell.setTextSize(10);
        } else if (offset == 1) {
            tvCell.setText(s.roomText());
            tvCell.setTextSize(10);
        } else if (offset == 2) {
            tvCell.setText(s.floor + "층");
            tvCell.setTextSize(10);
        }
        return tvCell;
    }
}
