package com.changhwan.campuswizard.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.Candidate;
import com.changhwan.campuswizard.model.Criterion;
import com.changhwan.campuswizard.model.TimetableMaker;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.ArrayList;
import java.util.List;

// 3단계: 우선순위로 거른 추천 시간표를 탭으로 고르며 큰 시간표로 확인하고, 아래로 스크롤하면 요일별 이동 경로 지도
// "전체 보기"로 가능한 시간표 전체를 목록에서 훑어 고를 수도 있음
public class StepResultFragment extends Fragment {
    private WizardViewModel wizard;
    private Campus campus;
    private TimetableController controller;
    private final List<View> tabs = new ArrayList<>();
    private TextView tvSummary;
    private RouteSection route;
    private BottomSheetDialog allSheet;   // 화면이 다시 만들어질 때 열려 있으면 닫기 위해 보관

    public StepResultFragment() {
        super(R.layout.fragment_step_result);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        wizard = new ViewModelProvider(requireActivity()).get(WizardViewModel.class);
        tabs.clear();   // 뷰가 다시 만들어져도 이전 탭이 남지 않게
        tvSummary = view.findViewById(R.id.tvSummary);
        View timetable = view.findViewById(R.id.timetable);
        controller = new TimetableController(timetable);

        if (wizard.candidates.isEmpty()) {
            timetable.setVisibility(View.GONE);
            tvSummary.setVisibility(View.GONE);
            view.findViewById(R.id.routeBox).setVisibility(View.GONE);
            view.findViewById(R.id.btnAll).setVisibility(View.GONE);
            view.findViewById(R.id.tvEmpty).setVisibility(View.VISIBLE);
            return;
        }
        List<String> mine = new ArrayList<>();
        for (Criterion c : wizard.ranking) mine.add(c.emoji + " " + getString(c.nameRes));
        ((TextView) view.findViewById(R.id.tvPriority)).setText(getString(R.string.result_priority, String.join(" › ", mine)));
        String[] focus = getResources().getStringArray(R.array.result_focus);
        LinearLayout tabBox = view.findViewById(R.id.tabs);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < wizard.candidates.size(); i++) {
            View tab = inflater.inflate(R.layout.item_result_tab, tabBox, false);
            ((TextView) tab.findViewById(R.id.tvTabTitle)).setText(getString(R.string.result_tab, i + 1));
            ((TextView) tab.findViewById(R.id.tvTabFocus)).setText(focus[i]);
            Candidate candidate = wizard.candidates.get(i);
            tab.setOnClickListener(v -> {
                wizard.chosen = candidate;
                refresh();
            });
            tabs.add(tab);
            tabBox.addView(tab);
        }

        campus = Campus.load(requireContext());
        route = new RouteSection(view.findViewById(R.id.routeBox), campus);
        MaterialButton all = view.findViewById(R.id.btnAll);
        all.setText(getString(R.string.result_all_btn, wizard.allCandidates.size()));
        all.setOnClickListener(v -> openAll());
        refresh();
    }

    private void refresh() {
        Candidate c = wizard.chosen;
        for (int i = 0; i < tabs.size(); i++) tabs.get(i).setActivated(wizard.candidates.get(i) == c);
        controller.show(c.meetings);
        String summary = getString(R.string.result_summary, c.days, RouteSection.totalMoveMin(c.meetings, campus), c.morningMin / 60.0);
        if (!wizard.candidates.contains(c)) summary += getString(R.string.result_not_picked);
        tvSummary.setText(summary);

        route.show(c.meetings, null);
    }

    @Override
    public void onDestroyView() {
        if (allSheet != null) allSheet.dismiss();   // 회전 등으로 뷰가 사라질 때 창이 새지 않게
        allSheet = null;
        super.onDestroyView();
    }

    // 가능한 시간표 전체 목록 바텀시트: 정렬 칩으로 순서를 바꾸고, 행을 누르면 그 시간표를 고르고 닫음
    private void openAll() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        allSheet = dialog;
        View sheet = LayoutInflater.from(requireContext()).inflate(R.layout.sheet_all_timetables, null);
        int total = wizard.allCandidates.size();
        ((TextView) sheet.findViewById(R.id.tvTitle)).setText(getString(R.string.result_all_title, total));
        TextView note = sheet.findViewById(R.id.tvNote);
        if (TimetableMaker.truncated(total)) {
            note.setText(getString(R.string.result_all_truncated, total));
            note.setVisibility(View.VISIBLE);
        }

        RecyclerView list = sheet.findViewById(R.id.list);
        list.getLayoutParams().height = (int) (getResources().getDisplayMetrics().heightPixels * 0.55);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        CandidateAdapter adapter = new CandidateAdapter(wizard.allCandidates, wizard.candidates, wizard.chosen, campus, c -> {
            wizard.chosen = c;
            refresh();
            dialog.dismiss();
        });
        list.setAdapter(adapter);

        ChipGroup chips = sheet.findViewById(R.id.sortChips);
        String[] labels = getResources().getStringArray(R.array.sort_labels);
        TimetableMaker.SortBy[] sorts = TimetableMaker.SortBy.values();
        for (int i = 0; i < sorts.length; i++) {
            TimetableMaker.SortBy by = sorts[i];
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_filter_chip, chips, false);
            chip.setId(View.generateViewId());
            chip.setText(labels[i]);
            chip.setChecked(by == wizard.sortBy);
            chip.setOnCheckedChangeListener((b, on) -> {
                if (!on) return;
                wizard.sortAll(by);
                adapter.notifyDataSetChanged();
                list.scrollToPosition(0);
            });
            chips.addView(chip);
        }

        dialog.setContentView(sheet);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.show();
    }
}
