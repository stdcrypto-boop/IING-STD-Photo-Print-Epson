package com.iingstd.photoprint;
import android.app.*;
import android.content.*;
import android.hardware.usb.*;
import android.os.*;
import android.widget.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicBoolean;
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
 UsbDevice found=null;for(UsbDevice d:manager.getDeviceList().values())if(isL3210(d)){found=d;break;}
 if(found==null){status.setText("Epson belum terdeteksi • nyalakan printer dan sambungkan OTG");return;}
 UsbDevice d=found;String label=String.format(java.util.Locale.US,"Epson USB %04X:%04X",d.getVendorId(),d.getProductId());
 if(!manager.hasPermission(d)){status.setText(label+" • izin USB diperlukan");if(ask&&!pending&&requested!=d.getDeviceId()){pending=true;requested=d.getDeviceId();try{manager.requestPermission(d,PendingIntent.getBroadcast(a,0,new Intent(action).setPackage(a.getPackageName()),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));}catch(Exception e){pending=false;status.setText(label+" • "+e.getMessage());}}return;}
 boolean bulk=false;for(int j=0;j<d.getInterfaceCount();j++){UsbInterface it=d.getInterface(j);if(it.getInterfaceClass()!=7)continue;for(int k=0;k<it.getEndpointCount();k++){UsbEndpoint ep=it.getEndpoint(k);if(ep.getType()==UsbConstants.USB_ENDPOINT_XFER_BULK&&ep.getDirection()==UsbConstants.USB_DIR_OUT)bulk=true;}}
 status.setText(label+" • izin diberikan • "+(bulk?"endpoint cetak USB tersedia":"interface cetak standar belum ditemukan"));
 }
 void diagnose(){
 if(!busy.compareAndSet(false,true)){status.setText("Tunggu pekerjaan USB yang sedang berjalan.");return;}
 status.setText("Membaca identitas printer...");
 new Thread(()->{StringBuilder report=new StringBuilder();try{
 UsbDevice d=null;for(UsbDevice x:manager.getDeviceList().values())if(isL3210(x)&&manager.hasPermission(x)){d=x;break;}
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
 }catch(Exception e){report.append(e.getMessage());}finally{busy.set(false);}String result=report.length()==0?"Interface printer tidak ditemukan":report.toString();a.runOnUiThread(()->{status.setText(result);if(!a.isFinishing())new AlertDialog.Builder(a).setTitle("Diagnostik Epson USB").setMessage(result).setPositiveButton("Tutup",null).setNeutralButton("Salin",(dialog,w)->{android.content.ClipboardManager cm=(android.content.ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("Epson USB",result));}).show();});}).start();
 }
 
 void sendTest(android.net.Uri uri){
 if(!busy.compareAndSet(false,true))return;status.setText("Memeriksa file uji Epson...");
 new Thread(()->{String result;try{
 byte[] data;try(java.io.InputStream in=a.getContentResolver().openInputStream(uri)){if(in==null)throw new java.io.IOException("File tidak tersedia");java.io.BufferedInputStream buffered=new java.io.BufferedInputStream(in);buffered.mark(4);int first=buffered.read(),second=buffered.read();buffered.reset();java.io.InputStream source=buffered;if(first==80&&second==75){java.util.zip.ZipInputStream zip=new java.util.zip.ZipInputStream(buffered);java.util.zip.ZipEntry entry=zip.getNextEntry();if(entry==null||entry.isDirectory()||!entry.getName().equals("L3210-test.prn"))throw new java.io.IOException("ZIP uji tidak valid");source=zip;}java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=source.read(b))!=-1){out.write(b,0,n);if(out.size()>80410)throw new java.io.IOException("File bukan PRN uji");}data=out.toByteArray();}
 StringBuilder hash=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(data))hash.append(String.format(java.util.Locale.US,"%02x",b&255));
 if(!hash.toString().equals("20da7754654d37f0526c31989bebd962da0b0df03db6b4d93c032d8b9fbcb75e"))throw new java.io.IOException("File berbeda dari PRN asli. Ukuran: "+data.length+" byte. SHA-256: "+hash.toString()+" (harus 80410 byte; SHA diawali 20da7754).");
 long sent = send(new java.io.ByteArrayInputStream(data));
 result = "USB terkirim " + sent + " byte. Periksa hasil di printer.";
 }catch(Exception e){result="Uji gagal: "+e.getMessage();}final String message=result;a.runOnUiThread(()->{busy.set(false);status.setText(message);if(!a.isFinishing())new AlertDialog.Builder(a).setTitle("Hasil uji PRN").setMessage(message).setPositiveButton("OK",null).show();});}).start();
 }
 private static final AtomicBoolean busy = new AtomicBoolean();

 boolean beginDocument() { return busy.compareAndSet(false, true); }
 void endDocument() { busy.set(false); }

 private static boolean isL3210(UsbDevice device) {
     return device.getVendorId() == 0x04b8 && device.getProductId() == 0x1188;
 }

 boolean ready() {
     if (manager == null) return false;
     for (UsbDevice device : manager.getDeviceList().values()) {
         if (isL3210(device) && manager.hasPermission(device)) return true;
     }
     return false;
 }

 long send(InputStream input) throws IOException {
     UsbDevice printer = null;
     if (manager != null) {
         for (UsbDevice device : manager.getDeviceList().values()) {
             if (isL3210(device) && manager.hasPermission(device)) {
                 printer = device;
                 break;
             }
         }
     }
     if (printer == null) throw new IOException("Sambungkan Epson L3210 dan izinkan USB");
     for (int i = 0; i < printer.getInterfaceCount(); i++) {
         UsbInterface iface = printer.getInterface(i);
         if (iface.getInterfaceClass() != 7 || iface.getInterfaceProtocol() != 2
                 || iface.getAlternateSetting() != 0) continue;
         for (int j = 0; j < iface.getEndpointCount(); j++) {
             UsbEndpoint endpoint = iface.getEndpoint(j);
             if (endpoint.getType() == UsbConstants.USB_ENDPOINT_XFER_BULK
                     && endpoint.getDirection() == UsbConstants.USB_DIR_OUT) {
                 return transfer(printer, iface, endpoint, input);
             }
         }
     }
     throw new IOException("Endpoint printer protocol 2 tidak ditemukan");
 }

 private long transfer(UsbDevice printer, UsbInterface iface, UsbEndpoint endpoint,
                       InputStream input) throws IOException {
     UsbDeviceConnection connection = manager.openDevice(printer);
     if (connection == null) throw new IOException("USB gagal dibuka");
     try {
         if (!connection.claimInterface(iface, true)) throw new IOException("Interface sibuk");
         try {
             byte[] id = new byte[1024];
             int length = connection.controlTransfer(0xA1, 0, 0,
                     (iface.getId() << 8) | iface.getAlternateSetting(), id, id.length, 2000);
             if (length < 2 || !new String(id, 2, length - 2,
                     java.nio.charset.StandardCharsets.US_ASCII).toUpperCase(java.util.Locale.US)
                     .contains("L3210")) {
                 throw new IOException("Model L3210 tidak terverifikasi");
             }
             byte[] buffer = new byte[8192];
             long sent = 0;
             int size;
             while ((size = input.read(buffer)) != -1) {
                 int offset = 0;
                 while (offset < size) {
                     int count = connection.bulkTransfer(endpoint, buffer, offset, size - offset, 5000);
                     if (count <= 0) {
                         throw new IOException("Transfer berhenti setelah " + sent
                                 + " byte. Periksa printer sebelum mengulang.");
                     }
                     offset += count;
                     sent += count;
                 }
             }
             return sent;
         } finally {
             connection.releaseInterface(iface);
         }
     } finally {
         connection.close();
     }
 }
 void retry(){requested=-1;refresh(true);}
}
