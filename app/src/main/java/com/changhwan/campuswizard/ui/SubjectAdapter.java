package com.changhwan.campuswizard.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Section;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 과목 목록. 담은 과목은 바로 아래에 분반 행이 펼쳐짐
public class SubjectAdapter extends BaseAdapter {
    // 목록의 한 줄. section 이 null 이면 과목 행, 아니면 그 과목의 분반 행
    public static class Row {
        public final String code;
        public final Section section;

        Row(String code, Section section) {
            this.code = code;
            this.section = section;
        }
    }

    private final Map<String, List<Section>> catalog;   // 과목번호 -> 분반들
    private final Map<String, Set<String>> picked;      // 과목번호 -> 남긴 분반 번호들
    private final Set<String> expanded;                 // 분반 행을 펼친 과목번호들
    private List<String> shown = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();

    public SubjectAdapter(Map<String, List<Section>> catalog, Map<String, Set<String>> picked, Set<String> expanded) {
        this.catalog = catalog;
        this.picked = picked;
        this.expanded = expanded;
        filter("");
    }

    // 과목명이나 과목번호에 query 가 들어 있는 과목만 보임
    public void filter(String query) {
        String q = query.trim().toLowerCase();
        shown = new ArrayList<>();
        for (String code : catalog.keySet()) {
            if (code.toLowerCase().contains(q) || catalog.get(code).get(0).name.toLowerCase().contains(q)) shown.add(code);
        }
        notifyDataSetChanged();
    }

    // 담긴 상태가 바뀔 때마다 보여 줄 줄들을 다시 만듦. 담은 과목만, 그중 펼친 것만 분반 행이 붙음
    @Override
    public void notifyDataSetChanged() {
        expanded.retainAll(picked.keySet());   // 뺀 과목은 접힌 걸로
        rows.clear();
        for (String code : shown) {
            rows.add(new Row(code, null));
            if (expanded.contains(code)) {
                for (Section s : catalog.get(code)) rows.add(new Row(code, s));
            }
        }
        super.notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return rows.size();
    }

    @Override
    public Object getItem(int position) {
        return rows.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getViewTypeCount() {
        return 2;
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).section == null ? 0 : 1;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Row row = rows.get(position);
        Context context = parent.getContext();
        boolean subject = row.section == null;
        View view = convertView != null ? convertView : LayoutInflater.from(context)
                .inflate(subject ? R.layout.item_subject : R.layout.item_section, parent, false);

        if (subject) {
            List<Section> sections = catalog.get(row.code);
            Set<String> chosen = picked.get(row.code);
            ((ImageView) view.findViewById(R.id.ivState))
                    .setImageResource(chosen != null ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);
            ((TextView) view.findViewById(R.id.tvName)).setText(sections.get(0).name);
            ((TextView) view.findViewById(R.id.tvInfo)).setText(chosen == null
                    ? context.getString(R.string.section_count, sections.size())
                    : context.getString(R.string.section_selected, chosen.size(), sections.size()));
            // 담은 과목에만 접기/펼치기 버튼이 보임
            boolean open = expanded.contains(row.code);
            ImageView toggle = view.findViewById(R.id.ivToggle);
            toggle.setVisibility(chosen != null ? View.VISIBLE : View.GONE);
            toggle.setRotation(open ? 180 : 0);
            toggle.setOnClickListener(v -> {
                if (open) expanded.remove(row.code);
                else expanded.add(row.code);
                notifyDataSetChanged();
            });
        } else {
            Section s = row.section;
            ((CheckBox) view.findViewById(R.id.cbSection)).setChecked(picked.get(row.code).contains(s.number));
            ((TextView) view.findViewById(R.id.tvHead))
                    .setText(context.getString(R.string.section_head, s.number, s.category, s.professor));
            ((TextView) view.findViewById(R.id.tvTime)).setText(s.summary());
        }
        return view;
    }
}
