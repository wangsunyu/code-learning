package com.example.day40;

import androidx.lifecycle.ViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

/**
 * 高频股票行情 ViewModel。
 * 演示 onBackpressureLatest + sample 的组合，确保 UI 以 60fps 平滑渲染。
 */
public class StockTickerViewModel extends ViewModel {

    private final CompositeDisposable disposables = new CompositeDisposable();

    public void startTicker(PriceSource source, PriceRenderer renderer) {
        disposables.add(
            source.prices()
                .onBackpressureLatest()
                .sample(16, TimeUnit.MILLISECONDS)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(renderer::render)
        );
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.clear();
    }

    public interface PriceSource {
        Flowable<BigDecimal> prices();
    }

    public interface PriceRenderer {
        void render(BigDecimal price);
    }
}
