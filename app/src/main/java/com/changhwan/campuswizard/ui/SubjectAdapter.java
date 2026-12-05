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
import com.changhwan.campuswizard.model.SectionFilter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 과목 목록. 조건에 맞는 분반이 있는 과목만 이수구분 헤더 아래에 보이고, 담은 과목은 바로 아래에 분반 행이 펼쳐짐
public class SubjectAdapter extends BaseAdapter {
    private static final int HEADER = 0, SUBJECT = 1, SECTION = 2;
    private static final int[] HEADER_TEXT = {R.string.header_major_req, R.string.header_major_opt,
            R.string.header_lib_req, R.string.header_lib_opt};

    // 목록의 한 줄. 헤더면 headerText 만, 과목 행이면 code, 분반 행이면 code 와 section
    public static class Row {
        public final int type;
        public final int headerText;
        public final String code;
        public final Section section;

        Row(int type, int headerText, String code, Section section) {
            this.type = type;
            this.headerText = headerText;
            this.code = code;
            this.section = section;
        }

        public boolean isSubject() {
            return type == SUBJECT;
        }

        public boolean isSection() {
            return type == SECTION;
        }
    }

    private final Map<String, List<Section>> catalog;   // 과목번호 -> 분반들
    private final WizardViewModel wizard;               // 담은 분반(picked)과 펼친 과목(expanded)
    private final Map<String, List<Section>> visible = new LinkedHashMap<>();   // 조건에 맞는 분반만, 화면 순서
    private final List<Row> rows = new ArrayList<>();

    public SubjectAdapter(Map<String, List<Section>> catalog, WizardViewModel wizard) {
        this.catalog = catalog;
        this.wizard = wizard;
    }

    // 검색어와 필터에 맞는 분반이 하나라도 있는 과목만 보임. 헤더 순서(전필→전선→교필→교선) 다음 과목명 가나다순
    public void show(String query, SectionFilter filter) {
        Map<String, List<Section>> matched = new LinkedHashMap<>();
        for (Map.Entry<String, List<Section>> e : catalog.entrySet()) {
            List<Section> ok = new ArrayList<>();
            for (Section s : e.getValue()) if (s.matchesQuery(query) && filter.matches(s, e.getValue())) ok.add(s);
            if (!ok.isEmpty()) matched.put(e.getKey(), ok);
        }
        List<String> codes = new ArrayList<>(matched.keySet());
        codes.sort(Comparator.comparingInt((String c) -> group(matched.get(c))).thenComparing(c -> matched.get(c).get(0).name));
        visible.clear();
        for (String c : codes) visible.put(c, matched.get(c));
        notifyDataSetChanged();
    }

    // 0 전공필수, 1 전공선택, 2 교양필수, 3 교양선택. 분반 중 하나라도 …필이면 필수로 봄 (분반마다 이수구분이 다를 수 있음)
    private static int group(List<Section> sections) {
        boolean required = false;
        for (Section s : sections) required |= s.category.endsWith("필");
        return (sections.get(0).isLiberal() ? 2 : 0) + (required ? 0 : 1);
    }

    public int subjectCount() {
        return visible.size();
    }

    // 담기 누를 때 담을 분반: 지금 조건에 맞는 분반만
    public List<String> visibleNumbers(String code) {
        List<String> numbers = new ArrayList<>();
        for (Section s : visible.get(code)) numbers.add(s.number);
        return numbers;
    }

    // 담긴 상태가 바뀔 때마다 보여 줄 줄들을 다시 만듦. 담은 과목만, 그중 펼친 것만 분반 행이 붙음
    @Override
    public void notifyDataSetChanged() {
        rows.clear();
        int lastGroup = -1;
        for (Map.Entry<String, List<Section>> e : visible.entrySet()) {
            int g = group(e.getValue());
            if (g != lastGroup) {
                rows.add(new Row(HEADER, HEADER_TEXT[g], null, null));
                lastGroup = g;
            }
            rows.add(new Row(SUBJECT, 0, e.getKey(), null));
            if (wizard.expanded.contains(e.getKey()) && wizard.picked.containsKey(e.getKey())) {
                for (Section s : e.getValue()) rows.add(new Row(SECTION, 0, e.getKey(), s));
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
    public boolean isEnabled(int position) {
        return rows.get(position).type != HEADER;   // 헤더는 눌리지 않음
    }

    @Override
    public int getViewTypeCount() {
        return 3;
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).type;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Row row = rows.get(position);
        Context context = parent.getContext();
        int layout = row.type == HEADER ? R.layout.item_header : row.type == SUBJECT ? R.layout.item_subject : R.layout.item_section;
        View view = convertView != null ? convertView : LayoutInflater.from(context).inflate(layout, parent, false);

        if (row.type == HEADER) {
            ((TextView) view).setText(row.headerText);
        } else if (row.type == SUBJECT) {
            List<Section> shown = visible.get(row.code);
            int total = catalog.get(row.code).size();
            Section first = shown.get(0);
            Set<String> chosen = wizard.picked.get(row.code);
            view.setActivated(chosen != null);   // 담은 과목 카드는 보라 테두리
            ((ImageView) view.findViewById(R.id.ivState))
                    .setImageResource(chosen != null ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);
            ((TextView) view.findViewById(R.id.tvName)).setText(first.name);
            String cat = categories(shown);
            ((TextView) view.findViewById(R.id.tvInfo)).setText(chosen == null
                    ? context.getString(R.string.section_count, cat, first.credits, shown.size())
                    : context.getString(R.string.section_selected, cat, first.credits, chosen.size(), total));
            ((TextView) view.findViewById(R.id.tvDays)).setText(dayPatterns(context, shown));
            TextView note = view.findViewById(R.id.tvNote);
            String extra = noteLine(shown);
            note.setText(extra);
            note.setVisibility(extra.isEmpty() ? View.GONE : View.VISIBLE);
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
            ((TextView) view.findViewById(R.id.tvTime)).setText(s.summaryWithRoom());
        }
        return view;
    }

    // 분반들의 이수구분을 겹치지 않게 "전선/전필"
    private static String categories(List<Section> sections) {
        Set<String> set = new LinkedHashSet<>();
        for (Section s : sections) set.add(s.category);
        return String.join("/", set);
    }

    // 분반들의 요일 묶음을 겹치지 않게 "월·수 / 화·금", 3개를 넘으면 "… 외 N"
    private static String dayPatterns(Context context, List<Section> sections) {
        Set<String> set = new LinkedHashSet<>();
        for (Section s : sections) set.add(s.days());
        List<String> all = new ArrayList<>(set);
        if (all.size() <= 3) return String.join(" / ", all);
        return context.getString(R.string.days_more, String.join(" / ", all.subList(0, 3)), all.size() - 3);
    }

    // 교양 영역과 비고 메모 한 줄 ("균형·인본 · 원격수업"). 없으면 빈 문자열
    private static String noteLine(List<Section> sections) {
        Set<String> parts = new LinkedHashSet<>();
        for (Section s : sections) {
            if (!s.area.isEmpty()) parts.add(s.area);
            if (!s.note.isEmpty()) parts.add(s.note);
        }
        return String.join(" · ", parts);
    }
}
