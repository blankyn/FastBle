package com.clj.blesample.comm;


import com.clj.fastble.data.BleDevice;

import java.util.ArrayList;
import java.util.List;

/**
 * 在 Demo 页面间同步分发设备断开事件。通知在调用线程执行，当前由主线程上的页面使用。
 * 观察者由管理器持有，页面销毁时应解除注册。
 */
public class ObserverManager implements Observable {

    /** 获取 Demo 页面共用的断开事件分发器。 */
    public static ObserverManager getInstance() {
        return ObserverManagerHolder.sObserverManager;
    }

    /**
     * 首次访问实例时由 JVM 初始化观察者管理器。
     */
    private static class ObserverManagerHolder {
        private static final ObserverManager sObserverManager = new ObserverManager();
    }

    private final List<Observer> observers = new ArrayList<>();

    /** 将观察者加入断开事件订阅列表。 */
    @Override
    public void addObserver(Observer obj) {
        observers.add(obj);
    }

    /** 移除列表中首个与传入对象相等的观察者。 */
    @Override
    public void deleteObserver(Observer obj) {
        int i = observers.indexOf(obj);
        if (i >= 0) {
            observers.remove(obj);
        }
    }

    /** 在调用线程向当前观察者同步分发设备断开事件。 */
    @Override
    public void notifyObserver(BleDevice bleDevice) {
        for (int i = 0; i < observers.size(); i++) {
            Observer o = observers.get(i);
            o.disConnected(bleDevice);
        }
    }

}
