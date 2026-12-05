package com.changhwan.campuswizard.ui;

import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.Section;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;

// 과목 입력 화면 ListView 어댑터
// 과목(그룹)의 첫 분반 위에는 과목 제목을 붙여서 과목별로 묶여 보이게 함
public class SectionAdapter extends BaseAdapter {
    Context context;
    ArrayList<Section> sections;
    Campus campus;
    String[] bgColors, textColors;

    SectionAdapter(Context context, ArrayList<Section> sections, Campus campus) {
        this.context = context;
        this.sections = sections;
        this.campus = campus;
        bgColors = context.getResources().getStringArray(R.array.course_colors);
        textColors = context.getResources().getStringArray(R.array.course_text_colors);
    }

    @Override
    public int getCount() {
        return sections.size();
    }

    @Override
    public Object getItem(int position) {
        return sections.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = View.inflate(context, R.layout.item_section, null);
        }
        View layoutHeader = convertView.findViewById(R.id.layoutHeader);
        View viewDot = convertView.findViewById(R.id.viewDot);
        TextView tvName = convertView.findViewById(R.id.tvName);
        TextView tvGroupSize = convertView.findViewById(R.id.tvGroupSize);
        TextView tvNo = convertView.findViewById(R.id.tvNo);
        TextView tvTime = convertView.findViewById(R.id.tvTime);
        TextView tvInfo = convertView.findViewById(R.id.tvInfo);

        Section s = sections.get(position);
        int bg = Color.parseColor(bgColors[s.group % bgColors.length]);
        int fg = Color.parseColor(textColors[s.group % textColors.length]);

        // 과목의 첫 분반이면 과목 제목 보이기
        boolean firstOfGroup = (position == 0 || sections.get(position - 1).group != s.group);
        layoutHeader.setVisibility(firstOfGroup ? View.VISIBLE : View.GONE);
        if (firstOfGroup) {
            int size = Section.groupSizes(sections)[s.group];
            tvName.setText(s.name);
            tvGroupSize.setText("분반 " + size + "개 중 1개 선택");
            viewDot.setBackgroundTintList(ColorStateList.valueOf(fg));
        }

        tvNo.setText(String.format("%02d", s.no));
        tvNo.setTextColor(fg);
        tvNo.setBackgroundTintList(ColorStateList.valueOf(bg));
        // 같은 분반의 두 번째 칸부터는 번호를 흐리게
        boolean sameAsAbove = position > 0 && sections.get(position - 1).sameBundle(s);
        tvNo.setAlpha(sameAsAbove ? 0.35f : 1f);
        tvTime.setText(s.timeText());
        // "09:00–11:50 · 7-211 (2층, 엘베)" : 엘리베이터 없는 2층 이상이면 "계단"
        String how = campus.elevator[s.building] ? ", 엘베" : s.floor > 1 ? ", 계단" : "";
        tvInfo.setText(s.clockText() + "  ·  " + s.roomText() + " (" + s.floor + "층" + how + ")");
        return convertView;
    }
}
