package com.clj.blesample.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.clj.blesample.R;
import com.clj.fastble.BleManager;
import com.clj.fastble.data.BleDevice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 显示扫描到的设备和当前连接状态，将行内按钮事件交给页面处理。
 * 设备键索引用于更新和删除列表项，列表结构变化后需要同步重建。
 */
public class DeviceAdapter extends RecyclerView.Adapter<DeviceAdapter.ViewHolder> {

    private final List<BleDevice> bleDeviceList = new ArrayList<>();
    private final Map<String, Integer> keyIndexMap = new HashMap<>();

    /** 按设备键替换已有列表项，首次出现时追加并登记索引。 */
    public void addDevice(BleDevice bleDevice) {
        String key = bleDevice.getKey();
        Integer existingIndex = keyIndexMap.get(key);
        if (existingIndex != null) {
            bleDeviceList.set(existingIndex, bleDevice);
        } else {
            keyIndexMap.put(key, bleDeviceList.size());
            bleDeviceList.add(bleDevice);
        }
    }

    /** 按设备键删除列表项，并同步重建后续位置的索引。 */
    public void removeDevice(BleDevice bleDevice) {
        String key = bleDevice.getKey();
        Integer index = keyIndexMap.remove(key);
        if (index != null) {
            bleDeviceList.remove(index.intValue());
            rebuildIndex();
        }
    }

    /**
     * 保留已连接项，替换当前扫描结果并重建设备键索引。
     */
    public void setScanResult(List<BleDevice> devices) {
        clearScanDevice();
        bleDeviceList.addAll(devices);
        rebuildIndex();
    }

    /** 移除当前已连接的列表项，并按剩余项目重建索引。 */
    public void clearConnectedDevice() {
        Iterator<BleDevice> iterator = bleDeviceList.iterator();
        while (iterator.hasNext()) {
            BleDevice device = iterator.next();
            if (BleManager.getInstance().isConnected(device)) {
                iterator.remove();
            }
        }
        rebuildIndex();
    }

    /** 移除未连接的扫描项，保留已连接设备。 */
    public void clearScanDevice() {
        Iterator<BleDevice> iterator = bleDeviceList.iterator();
        while (iterator.hasNext()) {
            BleDevice device = iterator.next();
            if (!BleManager.getInstance().isConnected(device)) {
                iterator.remove();
            }
        }
        rebuildIndex();
    }

    /** 重新建立设备键到列表位置的映射。 */
    private void rebuildIndex() {
        keyIndexMap.clear();
        for (int i = 0; i < bleDeviceList.size(); i++) {
            keyIndexMap.put(bleDeviceList.get(i).getKey(), i);
        }
    }

    /** 返回当前设备列表的项目数。 */
    @Override
    public int getItemCount() {
        return bleDeviceList.size();
    }

    /** 创建可复用的设备行及其控件持有者。 */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.adapter_device, parent, false);
        return new ViewHolder(view);
    }

    /** 绑定指定设备的信息和连接状态，并将三个按钮关联到该设备。 */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final BleDevice bleDevice = bleDeviceList.get(position);
        if (bleDevice == null) return;

        boolean isConnected = BleManager.getInstance().isConnected(bleDevice);
        holder.txt_name.setText(bleDevice.getName());
        holder.txt_mac.setText(bleDevice.getMac());
        holder.txt_rssi.setText(String.valueOf(bleDevice.getRssi()));

        if (isConnected) {
            holder.img_blue.setImageResource(R.mipmap.ic_blue_connected);
            holder.txt_name.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.colorPrimary));
            holder.txt_mac.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.colorPrimary));
            holder.layout_idle.setVisibility(View.GONE);
            holder.layout_connected.setVisibility(View.VISIBLE);
        } else {
            holder.img_blue.setImageResource(R.mipmap.ic_blue_remote);
            holder.txt_name.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary));
            holder.txt_mac.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
            holder.layout_idle.setVisibility(View.VISIBLE);
            holder.layout_connected.setVisibility(View.GONE);
        }

        holder.btn_connect.setOnClickListener(new View.OnClickListener() {
            /** 把连接按钮操作转发给页面监听器。 */
            @Override
            public void onClick(View v) {
                if (mListener != null) mListener.onConnect(bleDevice);
            }
        });
        holder.btn_disconnect.setOnClickListener(new View.OnClickListener() {
            /** 把断开按钮操作转发给页面监听器。 */
            @Override
            public void onClick(View v) {
                if (mListener != null) mListener.onDisConnect(bleDevice);
            }
        });
        holder.btn_detail.setOnClickListener(new View.OnClickListener() {
            /** 把详情按钮操作转发给页面监听器。 */
            @Override
            public void onClick(View v) {
                if (mListener != null) mListener.onDetail(bleDevice);
            }
        });
    }

    /**
     * 缓存设备行的状态与操作控件，供 RecyclerView 复用。
     */
    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView img_blue;
        TextView txt_name;
        TextView txt_mac;
        TextView txt_rssi;
        LinearLayout layout_idle;
        LinearLayout layout_connected;
        Button btn_disconnect;
        Button btn_connect;
        Button btn_detail;

        /** 从设备行查找并缓存状态、文本和按钮控件。 */
        ViewHolder(View itemView) {
            super(itemView);
            img_blue = itemView.findViewById(R.id.img_blue);
            txt_name = itemView.findViewById(R.id.txt_name);
            txt_mac = itemView.findViewById(R.id.txt_mac);
            txt_rssi = itemView.findViewById(R.id.txt_rssi);
            layout_idle = itemView.findViewById(R.id.layout_idle);
            layout_connected = itemView.findViewById(R.id.layout_connected);
            btn_disconnect = itemView.findViewById(R.id.btn_disconnect);
            btn_connect = itemView.findViewById(R.id.btn_connect);
            btn_detail = itemView.findViewById(R.id.btn_detail);
        }
    }

    /**
     * 把设备行上的连接、断开和详情操作交给宿主页面。
     */
    public interface OnDeviceClickListener {
        /** 请求宿主为该设备发起连接。 */
        void onConnect(BleDevice bleDevice);
        /** 请求宿主主动断开该设备。 */
        void onDisConnect(BleDevice bleDevice);
        /** 请求宿主打开该设备的操作详情。 */
        void onDetail(BleDevice bleDevice);
    }

    private OnDeviceClickListener mListener;

    /** 登记处理设备行按钮操作的页面监听器。 */
    public void setOnDeviceClickListener(OnDeviceClickListener listener) {
        this.mListener = listener;
    }

}
