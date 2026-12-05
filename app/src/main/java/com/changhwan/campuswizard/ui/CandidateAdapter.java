package com.changhwan.campuswizard.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.Candidate;
import java.util.List;
import java.util.function.Consumer;

// 가능한 시간표 전체 목록. 행마다 미니 시간표와 요약, 추천 3개에 든 조합엔 "추천 N" 표시, 지금 고른 조합은 강조
public class CandidateAdapter extends RecyclerView.Adapter<CandidateAdapter.Holder> {
    private final List<Candidate> items;        // 화면에 보이는 순서 (정렬을 바꾸면 notifyDataSetChanged)
    private final List<Candidate> recommended;
    private final Candidate chosen;
    private final Campus campus;
    private final Consumer<Candidate> onPick;

    public CandidateAdapter(List<Candidate> items, List<Candidate> recommended, Candidate chosen, Campus campus,
                            Consumer<Candidate> onPick) {
        this.items = items;
        this.recommended = recommended;
        this.chosen = chosen;
        this.campus = campus;
        this.onPick = onPick;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final MiniTimetableView mini;
        final TextView badge, line, detail;

        Holder(View v) {
            super(v);
            mini = v.findViewById(R.id.mini);
            badge = v.findViewById(R.id.tvBadge);
            line = v.findViewById(R.id.tvLine);
            detail = v.findViewById(R.id.tvDetail);
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_candidate, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Candidate c = items.get(position);
        h.mini.show(c.meetings);
        int rank = recommended.indexOf(c);   // Candidate 는 equals 가 없어 같은 객체인지로 비교됨
        h.badge.setVisibility(rank >= 0 ? View.VISIBLE : View.GONE);
        if (rank >= 0) h.badge.setText(h.itemView.getContext().getString(R.string.result_tab, rank + 1));
        h.line.setText(h.itemView.getContext().getString(R.string.cand_line, c.days,
                RouteSection.totalMoveMin(c.meetings, campus), c.morningMin / 60.0));
        h.detail.setText(h.itemView.getContext().getString(R.string.cand_detail, c.lunchMissDays, c.gapMin));
        h.itemView.setActivated(c == chosen);
        h.itemView.setOnClickListener(v -> onPick.accept(c));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}
