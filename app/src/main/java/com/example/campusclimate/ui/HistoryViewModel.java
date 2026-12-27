package com.example.campusclimate.ui;
import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.*;
import com.example.campusclimate.data.ReadingStore;
import com.example.campusclimate.model.WeatherReading;
import java.time.*;
import java.util.List;
public class HistoryViewModel extends AndroidViewModel {
    private final ReadingStore store;
    private final MutableLiveData<List<WeatherReading>> window = new MutableLiveData<>();
    private final MutableLiveData<List<WeatherReading>> day = new MutableLiveData<>();
    private final MutableLiveData<LocalDate> date = new MutableLiveData<>(LocalDate.now());
    private final Observer<Long> observer = v -> refresh();
    public HistoryViewModel(@NonNull Application app) {
        super(app); store = ReadingStore.get(app); store.changes().observeForever(observer);
    }
    private void refresh() {
        LocalDate selected = date.getValue();
        ZoneId zone = ZoneId.systemDefault();
        long start = selected.atStartOfDay(zone).toEpochSecond();
        long end = selected.plusDays(1).atStartOfDay(zone).toEpochSecond();
        store.execute(() -> {
            long now = System.currentTimeMillis()/1000;
            window.postValue(store.readings(now-3600,now+1,true));
            day.postValue(store.readings(start,end,true));
        });
    }
    public LiveData<List<WeatherReading>> getWindow() { return window; }
    public LiveData<List<WeatherReading>> getDay() { return day; }
    public LiveData<LocalDate> getSelectedDate() { return date; }
    public void selectDate(LocalDate d) { date.setValue(d); refresh(); }
    @Override protected void onCleared() { store.changes().removeObserver(observer); }
}
