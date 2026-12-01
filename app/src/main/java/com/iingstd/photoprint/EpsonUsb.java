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
 void diagnose(){
 status.setText("Membaca identitas printer...");
 new Thread(()->{StringBuilder report=new StringBuilder();try{
 UsbDevice d=null;for(UsbDevice x:manager.getDeviceList().values())if(x.getVendorId()==1208&&manager.hasPermission(x)){d=x;break;}
 if(d==null)throw new Exception("Sambungkan Epson dan izinkan USB");
 UsbDeviceConnection c=manager.openDevice(d);if(c==null)throw new Exception("Gagal membuka USB");
 try{for(int j=0;j<d.getInterfaceCount();j++){UsbInterface it=d.getInterface(j);if(it.getInterfaceClass()!=7)continue;
 report.append("Interface ").append(it.getId()).append(" alt ").append(it.getAlternateSetting()).append(" protocol ").append(it.getInterfaceProtocol()).append("\n");
 if(!c.claimInterface(it,false)){report.append("Interface sibuk\n");continue;}
 try{byte[] b=new byte[1024];int n=c.controlTransfer(0xA1,0,0,(it.getId()<<8)|it.getAlternateSetting(),b,b.length,2000);
 if(n>=2){int len=Math.min(n,((b[0]&255)<<8)|(b[1]&255));String id=new String(b,2,Math.max(0,len-2),java.nio.charset.StandardCharsets.US_ASCII);for(String field:id.split(";")){String key=field.trim().toUpperCase(java.util.Locale.US);if(key.startsWith("CMD:")||key.startsWith("MDL:")||key.startsWith("MFG:")||key.startsWith("COMMAND SET:")||key.startsWith("MODEL:"))report.append(field).append("\n");}}
 else report.append("Device ID tidak tersedia: ").append(n).append("\n");
 byte[] st=new byte[1];int k=c.controlTransfer(0xA1,1,0,it.getId(),st,1,2000);if(k==1)report.append(String.format(java.util.Locale.US,"Port status: %02X • kertas kosong: %s • error: %s\n",st[0]&255,(st[0]&32)!=0,(st[0]&8)==0));
 }finally{c.releaseInterface(it);}
 }}finally{c.close();}
 }catch(Exception e){report.append(e.getMessage());}String result=report.length()==0?"Interface printer tidak ditemukan":report.toString();a.runOnUiThread(()->{status.setText(result);if(!a.isFinishing())new AlertDialog.Builder(a).setTitle("Diagnostik Epson USB").setMessage(result).setPositiveButton("Tutup",null).setNeutralButton("Salin",(dialog,w)->{android.content.ClipboardManager cm=(android.content.ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("Epson USB",result));}).show();});}).start();
 }
 void retry(){requested=-1;refresh(true);}
}
