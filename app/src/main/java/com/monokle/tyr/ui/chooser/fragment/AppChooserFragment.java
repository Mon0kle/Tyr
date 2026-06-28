package com.monokle.tyr.ui.chooser.fragment;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.util.Log;

import androidx.recyclerview.widget.RecyclerView;

import com.monokle.tyr.R;
import com.monokle.tyr.ui.chooser.adapter.AppListAdapter;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;

public class AppChooserFragment extends BaseChooserFragment<ResolveInfo> {

    @Override
    protected String getTargetTypeLabel() {
        return "Application";
    }

    @Override
    protected void loadDataAsync() {
        Context appContext = getContext() != null ? getContext().getApplicationContext() : null;

        if (appContext == null) return;
        Executors.newSingleThreadExecutor().execute(() -> {
            Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
            mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> loadedList = appContext.getPackageManager().queryIntentActivities(mainIntent, 0);
            loadedList.sort(new ResolveInfo.DisplayNameComparator(appContext.getPackageManager()));

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    this.dataList = loadedList;
                    binding.textSelectedApp.setText(R.string.select_an_app);
                });
            }
        });
    }

    @Override
    protected RecyclerView.Adapter onCreateAdapter(List<ResolveInfo> data) {
        return new AppListAdapter(data, requireContext().getPackageManager(), chosenApp -> {
            String pkg = chosenApp.activityInfo.packageName;
            String name = chosenApp.loadLabel(requireContext().getPackageManager()).toString();
            onItemSelected(pkg, name);
        });
    }
}