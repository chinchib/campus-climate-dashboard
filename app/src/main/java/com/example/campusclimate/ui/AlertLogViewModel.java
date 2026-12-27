package com.example.campusclimate.ui;
import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.*;
import com.example.campusclimate.data.ReadingStore;
import com.example.campusclimate.model.AlertEntry;
import java.util.List;
public class AlertLogViewModel extends AndroidViewModel {
    private final ReadingStore store;
    private final MutableLiveData<List<AlertEntry>> alerts = new MutableLiveData<>();
    private final Observer<Long> observer = this::onChange;
    private void onChange(Long v) { store.execute(() -> alerts.postValue(store.alerts())); }
    public AlertLogViewModel(@NonNull Application app) {
        super(app); store = ReadingStore.get(app); store.changes().observeForever(observer);
    }
    public LiveData<List<AlertEntry>> getAlerts() { return alerts; }
    @Override protected void onCleared() { store.changes().removeObserver(observer); }
}
