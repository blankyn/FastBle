package com.clj.blesample.operation;


import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattService;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.clj.blesample.R;
import com.clj.blesample.comm.Observer;
import com.clj.blesample.comm.ObserverManager;
import com.clj.fastble.BleManager;
import com.clj.fastble.data.BleDevice;

import java.util.ArrayList;
import java.util.List;

/**
 * 承载设备服务列表、特征列表和操作台，保存当前选中的服务、特征和操作类型。
 * 当前设备收到断开事件时退出详情，销毁时清理本设备的特征回调和页面订阅。
 */
public class OperationActivity extends AppCompatActivity implements Observer {

    public static final String KEY_DATA = "key_data";

    private BleDevice bleDevice;
    private BluetoothGattService bluetoothGattService;
    private BluetoothGattCharacteristic characteristic;
    private int charaProp;

    private Toolbar toolbar;
    private List<Fragment> fragments = new ArrayList<>();
    private int currentPage = 0;
    private String[] titles = new String[3];

    /** 创建详情页和三个操作子页面，并订阅设备断开事件。 */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_operation);
        initData();
        initView();
        initPage();

        ObserverManager.getInstance().addObserver(this);
    }

    /** 退出详情页时清除当前设备的特征回调和断开事件订阅。 */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        BleManager.getInstance().clearCharacterCallback(bleDevice);
        ObserverManager.getInstance().deleteObserver(this);
    }

    /** 仅在断开事件对应当前设备时关闭详情页。 */
    @Override
    public void disConnected(BleDevice device) {
        if (device != null && bleDevice != null && device.getKey().equals(bleDevice.getKey())) {
            finish();
        }
    }

    /** 返回键优先回到上一操作层级，位于服务列表时退出页面。 */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (currentPage != 0) {
                currentPage--;
                changePage(currentPage);
                return true;
            } else {
                finish();
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    /** 绑定工具栏及其返回操作。 */
    private void initView() {
        toolbar = (Toolbar) findViewById(R.id.toolbar);
        toolbar.setTitle(titles[0]);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            /** 工具栏返回按钮优先回到上一层操作页，位于首页时退出详情。 */
            @Override
            public void onClick(View view) {
                if (currentPage != 0) {
                    currentPage--;
                    changePage(currentPage);
                } else {
                    finish();
                }
            }
        });
    }

    /** 从启动参数读取当前设备，并初始化三个页面的标题。 */
    private void initData() {
        bleDevice = getIntent().getParcelableExtra(KEY_DATA);
        if (bleDevice == null)
            finish();

        titles = new String[]{
                getString(R.string.service_list),
                getString(R.string.characteristic_list),
                getString(R.string.console)};
    }

    /** 创建操作子页面并打开初始服务列表。 */
    private void initPage() {
        prepareFragment();
        changePage(0);
    }

    /**
     * 按服务、特征和操作台的顺序切换页面，目标页按当前选项刷新内容。
     */
    public void changePage(int page) {
        currentPage = page;
        toolbar.setTitle(titles[page]);
        updateFragment(page);
        if (currentPage == 1) {
            ((CharacteristicListFragment) fragments.get(1)).showData();
        } else if (currentPage == 2) {
            ((CharacteristicOperationFragment) fragments.get(2)).showData();
        }
    }

    /** 预先添加服务、特征和操作台 Fragment，等待页面切换时显示。 */
    private void prepareFragment() {
        fragments.add(new ServiceListFragment());
        fragments.add(new CharacteristicListFragment());
        fragments.add(new CharacteristicOperationFragment());
        for (Fragment fragment : fragments) {
            getSupportFragmentManager().beginTransaction().add(R.id.fragment, fragment).hide(fragment).commit();
        }
    }

    /** 按给定位置显示目标 Fragment，并隐藏其余子页面。 */
    private void updateFragment(int position) {
        if (position > fragments.size() - 1) {
            return;
        }
        for (int i = 0; i < fragments.size(); i++) {
            FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
            Fragment fragment = fragments.get(i);
            if (i == position) {
                transaction.show(fragment);
            } else {
                transaction.hide(fragment);
            }
            transaction.commit();
        }
    }

    /** 返回当前详情页关联的 BLE 设备。 */
    public BleDevice getBleDevice() {
        return bleDevice;
    }

    /** 返回用户当前选中的 GATT 服务。 */
    public BluetoothGattService getBluetoothGattService() {
        return bluetoothGattService;
    }

    /** 保存选中的 GATT 服务，供特征列表加载。 */
    public void setBluetoothGattService(BluetoothGattService bluetoothGattService) {
        this.bluetoothGattService = bluetoothGattService;
    }

    /** 返回用户当前选中的 GATT 特征。 */
    public BluetoothGattCharacteristic getCharacteristic() {
        return characteristic;
    }

    /** 保存选中的 GATT 特征，供操作台定位。 */
    public void setCharacteristic(BluetoothGattCharacteristic characteristic) {
        this.characteristic = characteristic;
    }

    /** 返回操作台使用的操作类型值。 */
    public int getCharaProp() {
        return charaProp;
    }

    /** 保存用户选中的操作类型，供操作台选择控件和行为。 */
    public void setCharaProp(int charaProp) {
        this.charaProp = charaProp;
    }


}
