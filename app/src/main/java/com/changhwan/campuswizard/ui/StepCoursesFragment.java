package com.changhwan.campuswizard.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.transition.TransitionManager;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.CourseCatalog;
import com.changhwan.campuswizard.model.Section;
import com.changhwan.campuswizard.model.SectionFilter;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 1단계: 개설강좌에서 과목을 담으면 조건에 맞는 분반이 담기고, 원하는 분반만 남기도록 체크를 풀 수 있음.
// 전공·교양은 한 목록에 이수구분 헤더로 나뉘고, 조건은 [필터] 시트에서 고름
public class StepCoursesFragment extends Fragment {
    private final Map<String, List<Section>> catalog = new LinkedHashMap<>();   // 과목번호 -> 분반들
    private final SectionFilter filter = SectionFilter.defaults();
    private WizardViewModel wizard;
    private SubjectAdapter adapter;
    private TextView tvPicked, tvCount;
    private MaterialButton btnFilter;
    private ChipGroup chipsActive;
    private String query = "";

    public StepCoursesFragment() {
        super(R.layout.fragment_step_courses);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        wizard = new ViewModelProvider(requireActivity()).get(WizardViewModel.class);
        for (Section s : CourseCatalog.load(requireContext())) {
            catalog.computeIfAbsent(s.code, k -> new ArrayList<>()).add(s);
        }
        for (List<Section> sections : catalog.values()) sections.sort(Comparator.comparing(s -> s.number));
        tvPicked = view.findViewById(R.id.tvPicked);
        tvCount = view.findViewById(R.id.tvCount);
        btnFilter = view.findViewById(R.id.btnFilter);
        chipsActive = view.findViewById(R.id.chipsActive);
        adapter = new SubjectAdapter(catalog, wizard);

        ListView list = view.findViewById(R.id.lvSubjects);
        list.setAdapter(adapter);
        list.setEmptyView(view.findViewById(R.id.tvEmpty));
        list.setOnItemClickListener((parent, row, position, id) -> {
            SubjectAdapter.Row item = (SubjectAdapter.Row) adapter.getItem(position);
            if (item.isSubject()) {
                wizard.togglePicked(item.code, adapter.visibleNumbers(item.code));   // 지금 조건에 맞는 분반만 담김
            } else if (item.isSection()) {
                wizard.toggleSection(item.code, item.section.number);
            }
            adapter.notifyDataSetChanged();
            showCount();
        });

        ((EditText) view.findViewById(R.id.etSearch)).addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                query = s.toString();
                refresh();
            }
        });
        btnFilter.setOnClickListener(v -> openSheet());
        refresh();
        showCount();
    }

    // 검색어·필터가 바뀔 때마다 목록, 과목 수, 필터 버튼과 켜진 조건 칩을 다시 그림
    private void refresh() {
        adapter.show(query, filter);
        tvCount.setText(getString(R.string.subject_count, adapter.subjectCount()));
        List<SectionFilter.Active> actives = filter.actives();
        btnFilter.setText(getString(R.string.filter_button, actives.size()));
        chipsActive.removeAllViews();
        for (SectionFilter.Active a : actives) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_active_chip, chipsActive, false);
            chip.setText(label(a.groupId, a.value));
            chip.setOnCloseIconClickListener(v -> {
                filter.set(a.groupId, a.value, false);
                refresh();
            });
            chipsActive.addView(chip);
        }
    }

    // 칩에 쓸 이름: 학년·학점은 숫자 뒤에 단위를 붙임
    private String label(String groupId, String value) {
        if (groupId.equals(SectionFilter.GRADE)) return getString(R.string.chip_grade, value);
        if (groupId.equals(SectionFilter.CREDITS)) return getString(R.string.chip_credits, value);
        return value;
    }

    // 필터 바텀시트: SectionFilter.GROUPS 를 보고 그룹(제목 + 복수 선택 칩)을 만듦
    private void openSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheet = LayoutInflater.from(requireContext()).inflate(R.layout.sheet_filter, null);
        LinearLayout groups = sheet.findViewById(R.id.groups);
        MaterialButton apply = sheet.findViewById(R.id.btnApply);
        Runnable updateApply = () -> apply.setText(getString(R.string.filter_apply, adapter.subjectCount()));

        Map<String, View> boxes = new LinkedHashMap<>();   // 그룹 id -> 제목+칩 묶음 (보이고 숨기기용)
        Map<Chip, String[]> chips = new LinkedHashMap<>();  // 칩 -> {그룹 id, 값}
        TextView hint = new TextView(requireContext());
        hint.setText(R.string.filter_hint);
        hint.setTextColor(requireContext().getColor(R.color.sub));
        hint.setTextSize(13);
        boolean[] syncing = {false};   // 코드로 체크를 풀 때 리스너가 다시 돌지 않게
        // 선택 상태에 맞게 그룹을 나타내거나 숨기고, 숨겨진 그룹의 칩은 체크를 풂
        Runnable sync = () -> {
            syncing[0] = true;
            TransitionManager.beginDelayedTransition(groups);
            for (SectionFilter.Group g : SectionFilter.GROUPS) boxes.get(g.id).setVisibility(filter.isVisible(g) ? View.VISIBLE : View.GONE);
            boolean picked = filter.has(SectionFilter.CATEGORY, SectionFilter.MAJOR) || filter.has(SectionFilter.CATEGORY, SectionFilter.LIBERAL);
            hint.setVisibility(picked ? View.GONE : View.VISIBLE);
            for (Map.Entry<Chip, String[]> e : chips.entrySet()) e.getKey().setChecked(filter.has(e.getValue()[0], e.getValue()[1]));
            syncing[0] = false;
            refresh();
            updateApply.run();
        };
        for (SectionFilter.Group g : SectionFilter.GROUPS) {
            LinearLayout box = new LinearLayout(requireContext());
            box.setOrientation(LinearLayout.VERTICAL);
            TextView title = new TextView(requireContext());
            title.setText(g.title);
            title.setTextColor(requireContext().getColor(R.color.ink2));
            title.setTextSize(14);
            title.setPadding(0, 16, 0, 4);
            box.addView(title);
            ChipGroup row = new ChipGroup(requireContext());
            for (String value : g.options) {
                Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_filter_chip, row, false);
                chip.setText(label(g.id, value));
                chip.setChecked(filter.has(g.id, value));
                chip.setOnCheckedChangeListener((b, on) -> {
                    if (syncing[0]) return;
                    filter.set(g.id, value, on);
                    sync.run();
                });
                chips.put(chip, new String[]{g.id, value});
                row.addView(chip);
            }
            box.addView(row);
            box.setVisibility(filter.isVisible(g) ? View.VISIBLE : View.GONE);
            boxes.put(g.id, box);
            groups.addView(box);
            if (g.id.equals(SectionFilter.CATEGORY)) groups.addView(hint);   // 이수구분 바로 아래
        }
        hint.setVisibility(filter.has(SectionFilter.CATEGORY, SectionFilter.MAJOR) || filter.has(SectionFilter.CATEGORY, SectionFilter.LIBERAL) ? View.GONE : View.VISIBLE);
        sheet.findViewById(R.id.btnReset).setOnClickListener(v -> {
            filter.clear();
            sync.run();
        });
        apply.setOnClickListener(v -> dialog.dismiss());
        updateApply.run();
        dialog.setContentView(sheet);
        dialog.show();
    }

    private void showCount() {
        int major = 0, liberalCredits = 0;
        for (String code : wizard.picked.keySet()) {
            Section first = catalog.get(code).get(0);
            if (first.isLiberal()) liberalCredits += first.credits;
            else major += first.credits;
        }
        tvPicked.setText(getString(R.string.picked_count, major + liberalCredits, major, liberalCredits, wizard.picked.size()));
    }
}
