package tn.horizon.unicompanion.app;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import androidx.fragment.app.Fragment;

/** A tab inside MainActivity, with the activity's account and background loading. */
public abstract class TabFragment extends Fragment {
    protected BaseActivity base() {
        return (BaseActivity) requireActivity();
    }

    protected <T> void load(Tasks.Work<T> work, Tasks.Done<T> done, Tasks.Failed failed) {
        Tasks.run(getViewLifecycleOwner(), base().app(), work, done, failed);
    }

    /** Called when the tab becomes visible again or the activity resumes. */
    protected abstract void refresh();

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            refresh();
        }
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (!hidden && isResumed()) {
            refresh();
        }
    }
}
