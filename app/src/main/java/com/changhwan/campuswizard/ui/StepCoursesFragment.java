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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 1단계: 개설강좌에서 과목을 담으면 모든 분반이 남고, 원하는 분반만 남기도록 체크를 풀 수 있음
public class StepCoursesFragment extends Fragment {
    private final Map<String, List<Section>> catalog = new LinkedHashMap<>();   // 과목번호 -> 분반들
    private WizardViewModel wizard;
    private SubjectAdapter adapter;
    private TextView tvPicked;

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
        adapter = new SubjectAdapter(catalog, wizard.picked, wizard.expanded);

        ListView list = view.findViewById(R.id.lvSubjects);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, row, position, id) -> {
            SubjectAdapter.Row item = (SubjectAdapter.Row) adapter.getItem(position);
            Set<String> chosen = wizard.picked.get(item.code);
            if (item.section == null) {
                // 과목 행: 담으면 모든 분반이 남고, 다시 누르면 뺌
                if (chosen != null) {
                    wizard.picked.remove(item.code);
                } else {
                    Set<String> all = new LinkedHashSet<>();
                    for (Section s : catalog.get(item.code)) all.add(s.number);
                    wizard.picked.put(item.code, all);
                }
            } else {
                // 분반 행: 그 분반만 넣고 빼기, 하나도 안 남으면 과목도 뺌
                if (!chosen.remove(item.section.number)) chosen.add(item.section.number);
                if (chosen.isEmpty()) wizard.picked.remove(item.code);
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
                adapter.filter(s.toString());
            }
        });
        showCount();
    }

    private void showCount() {
        tvPicked.setText(getString(R.string.picked_count, wizard.picked.size()));
    }
}
