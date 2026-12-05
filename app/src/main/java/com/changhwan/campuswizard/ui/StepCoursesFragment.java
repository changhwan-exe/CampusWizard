package com.changhwan.campuswizard.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.CourseCatalog;
import com.changhwan.campuswizard.model.Section;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 1단계: 개설강좌에서 과목을 담으면 모든 분반이 남고, 원하는 분반만 남기도록 체크를 풀 수 있음
public class StepCoursesFragment extends Fragment {
    private final Map<String, List<Section>> catalog = new LinkedHashMap<>();   // 과목번호 -> 분반들
    private WizardViewModel wizard;
    private SubjectAdapter adapter;
    private TextView tvPicked;
    private String query = "";
    private boolean liberal;   // 지금 보는 쪽: 교양이면 true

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
        adapter = new SubjectAdapter(catalog, wizard);

        ListView list = view.findViewById(R.id.lvSubjects);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, row, position, id) -> {
            SubjectAdapter.Row item = (SubjectAdapter.Row) adapter.getItem(position);
            if (item.section == null) {
                List<String> numbers = new ArrayList<>();
                for (Section s : catalog.get(item.code)) numbers.add(s.number);
                wizard.togglePicked(item.code, numbers);
            } else {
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
                adapter.show(query, liberal);
            }
        });
        TextView tabMajor = view.findViewById(R.id.tabMajor), tabLiberal = view.findViewById(R.id.tabLiberal);
        tabMajor.setActivated(true);
        tabMajor.setOnClickListener(v -> switchTab(tabMajor, tabLiberal, false));
        tabLiberal.setOnClickListener(v -> switchTab(tabMajor, tabLiberal, true));
        showCount();
    }

    private void switchTab(TextView major, TextView liberalTab, boolean toLiberal) {
        liberal = toLiberal;
        major.setActivated(!toLiberal);
        liberalTab.setActivated(toLiberal);
        adapter.show(query, liberal);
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
