package com.iingstd.photoprint;
import android.app.*;
import android.content.*;
import android.hardware.usb.*;
import android.os.*;
import android.widget.*;
class EpsonUsb {
 final Activity a; final UsbManager manager; final TextView status;
 final String action; boolean pending; int requested=-1;
 EpsonUsb(Activity a, TextView status){this.a=a;this.status=status;manager=(UsbManager)a.getSystemService(Context.USB_SERVICE);action=a.getPackageName()+".USB_PERMISSION";
 IntentFilter f=new IntentFilter();f.addAction(action);f.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);f.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
 if(Build.VERSION.SDK_INT>=33)a.registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED);else a.registerReceiver(receiver,f);}
 final BroadcastReceiver receiver=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(action.equals(i.getAction())){pending=false;refresh(false);}else{if(UsbManager.ACTION_USB_DEVICE_DETACHED.equals(i.getAction())){pending=false;requested=-1;}refresh(true);}}};
 void close(){a.unregisterReceiver(receiver);}
 void refresh(boolean ask){
 if(manager==null){status.setText("USB Host tidak tersedia");return;}
 UsbDevice found=null;for(UsbDevice d:manager.getDeviceList().values())if(d.getVendorId()==1208){found=d;break;}
 if(found==null){status.setText("Epson belum terdeteksi • nyalakan printer dan sambungkan OTG");return;}
 UsbDevice d=found;String label=String.format(java.util.Locale.US,"Epson USB %04X:%04X",d.getVendorId(),d.getProductId());
 if(!manager.hasPermission(d)){status.setText(label+" • izin USB diperlukan");if(ask&&!pending&&requested!=d.getDeviceId()){pending=true;requested=d.getDeviceId();try{manager.requestPermission(d,PendingIntent.getBroadcast(a,0,new Intent(action).setPackage(a.getPackageName()),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));}catch(Exception e){pending=false;status.setText(label+" • "+e.getMessage());}}return;}
 boolean bulk=false;for(int j=0;j<d.getInterfaceCount();j++){UsbInterface it=d.getInterface(j);if(it.getInterfaceClass()!=7)continue;for(int k=0;k<it.getEndpointCount();k++){UsbEndpoint ep=it.getEndpoint(k);if(ep.getType()==UsbConstants.USB_ENDPOINT_XFER_BULK&&ep.getDirection()==UsbConstants.USB_DIR_OUT)bulk=true;}}
 status.setText(label+" • izin diberikan • "+(bulk?"endpoint cetak USB tersedia":"interface cetak standar belum ditemukan")+" • driver Epson belum siap");
 }
 void retry(){requested=-1;refresh(true);}
}
