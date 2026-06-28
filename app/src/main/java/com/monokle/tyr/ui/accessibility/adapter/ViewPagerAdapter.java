package com.monokle.tyr.ui.accessibility.adapter;


import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.monokle.tyr.ui.accessibility.fragment.AccessibilityFragment;
import com.monokle.tyr.ui.accessibility.fragment.LogAllViewsFragment;
import com.monokle.tyr.ui.accessibility.fragment.LogGeneralFragment;
import com.monokle.tyr.ui.accessibility.fragment.LogIDFragment;

public class ViewPagerAdapter extends FragmentStateAdapter {

    public ViewPagerAdapter(@NonNull AccessibilityFragment fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0: return new LogGeneralFragment();
            case 1: return new LogIDFragment();
            case 2: return new LogAllViewsFragment();
            default: return new LogGeneralFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 3;
    }
}
