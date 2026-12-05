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
    private final WizardViewModel wizard;               // 담은 분반(picked)과 펼친 과목(expanded)
    private List<String> shown = new ArrayList<>();
    private String query = "";
    private boolean liberal;   // true 면 교양, false 면 전공 과목만 보임
    private final List<Row> rows = new ArrayList<>();

    public SubjectAdapter(Map<String, List<Section>> catalog, WizardViewModel wizard) {
        this.catalog = catalog;
        this.wizard = wizard;
        show(query, liberal);
    }

    // 교양/전공 중 한쪽에서, 과목명이나 과목번호에 query 가 들어 있는 과목만 보임
    public void show(String query, boolean liberal) {
        this.query = query;
        this.liberal = liberal;
        String q = query.trim().toLowerCase();
        shown = new ArrayList<>();
        for (String code : catalog.keySet()) {
            Section first = catalog.get(code).get(0);
            if (first.isLiberal() != liberal) continue;
            if (code.toLowerCase().contains(q) || first.name.toLowerCase().contains(q)) shown.add(code);
        }
        notifyDataSetChanged();
    }

    // 담긴 상태가 바뀔 때마다 보여 줄 줄들을 다시 만듦. 담은 과목만, 그중 펼친 것만 분반 행이 붙음
    @Override
    public void notifyDataSetChanged() {
        rows.clear();
        for (String code : shown) {
            rows.add(new Row(code, null));
            if (wizard.expanded.contains(code)) {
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
            Set<String> chosen = wizard.picked.get(row.code);
            view.setActivated(chosen != null);   // 담은 과목 카드는 보라 테두리
            ((ImageView) view.findViewById(R.id.ivState))
                    .setImageResource(chosen != null ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);
            ((TextView) view.findViewById(R.id.tvName)).setText(sections.get(0).name);
            ((TextView) view.findViewById(R.id.tvInfo)).setText(chosen == null
                    ? context.getString(R.string.section_count, sections.get(0).credits, sections.size())
                    : context.getString(R.string.section_selected, sections.get(0).credits, chosen.size(), sections.size()));
            // 담은 과목에만 접기/펼치기 버튼이 보임
            boolean open = wizard.expanded.contains(row.code);
            ImageView toggle = view.findViewById(R.id.ivToggle);
            toggle.setVisibility(chosen != null ? View.VISIBLE : View.GONE);
            toggle.setRotation(open ? 180 : 0);
            toggle.setOnClickListener(v -> {
                wizard.toggleExpanded(row.code);
                notifyDataSetChanged();
            });
        } else {
            Section s = row.section;
            ((CheckBox) view.findViewById(R.id.cbSection)).setChecked(wizard.picked.get(row.code).contains(s.number));
            ((TextView) view.findViewById(R.id.tvHead))
                    .setText(context.getString(R.string.section_head, s.number, s.category, s.professor));
            ((TextView) view.findViewById(R.id.tvTime)).setText(s.summary());
        }
        return view;
    }
}
