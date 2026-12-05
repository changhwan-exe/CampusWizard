package com.changhwan.campuswizard.ui;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

// ViewPager2 어댑터: 순위마다 ResultFragment 한 장
public class ResultPagerAdapter extends FragmentStateAdapter {
    int count;

    ResultPagerAdapter(@NonNull FragmentActivity activity, int count) {
        super(activity);
        this.count = count;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return ResultFragment.newInstance(position);
    }

    @Override
    public int getItemCount() {
        return count;
    }
}
