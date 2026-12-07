# Flashback Actors Horse Crowd (0.1.0)

Addon Fabric 1.21.1 (client) untuk membuat crowd actor berkuda di replay Flashback, mirip menu Crowds
milik Flashback Actors. Dibuat untuk Flashback Actors 0.11.4 dan Flashback 0.39.10.

## Memakai
Buka replay, lalu tekan **J** (bisa diganti di Controls) atau jalankan `/horsecrowd`.
Gunakan GUI Scale 2 atau 3 supaya semua tombol muat di layar.

### Halaman Crowd
- Riders: 1 sampai 400.
- Formasi: Ranks (blok), Line abreast, Column, Wedge (segitiga), Inverted wedge, Echelon kiri/kanan,
  Hollow square, Circle, Skirmish (acak longgar).
- Side gap / Rank gap: jarak samping dan jarak antar baris. Per rank: jumlah per baris (blok dan kolom).
- Gait: Walk 2, Trot 4,4, Canter 6,8 blok/detik (nilai Icy's Better Horses). Gallop memakai angka
  "Gallop speed" (kecepatan puncak kuda, sekitar 7 sampai 15).
- Horse: kuda vanila, Random breed, atau satu jenis kuda dari Better Horses (jika terpasang).
- Skin pool: pool skin dari Actors (yang sama dengan menu Crowds). Skin dipilih acak per rider.
- Seed: New = hasil baru tiap generate, Keep = hasil sama. Reroll seed mengganti seed sekarang.
- Pick route in the world: klik kanan di tanah untuk menambah titik (titik pertama = awal, arah dari
  titik berikutnya), klik kiri untuk selesai. Minimal 2 titik.
- Generate riders: rider ditambahkan sebagai actor biasa, mulai dari posisi playhead.

### Halaman Equipment
Isi id item (misalnya `minecraft:iron_helmet`) per slot. "Whole crowd" berlaku untuk semua rider;
"One rider" mengatur satu rider dan menimpa crowd. Di mode One rider, kosong = ikut crowd, dan
`none` = sengaja tanpa item. Untuk gear ODM, isi id item-nya (lihat id lewat F3+H di inventory).

## Build
Upload semua isi folder ke repository GitHub (termasuk `.github`), tunggu Actions, ambil jar di Artifacts.

## Batasan versi pertama
- Dibuat dari analisis bytecode tanpa menjalankan game, jadi perlu diuji dan kemungkinan butuh perbaikan.
- Gear ODM hanya terlihat sebagai perlengkapan; kawat, bilah, dan swing tidak muncul di crowd.
- Pelana belum dipasang. Tinggi tanah diambil dari peta tinggi chunk yang sudah dimuat; di dalam
  bangunan atau chunk yang belum dimuat, tinggi mengikuti titik rute.
- Belokan tajam membuat formasi kaku berputar; pakai belokan landai untuk hasil terbaik.
- Crowd besar menghasilkan banyak data: 400 rider dengan rute panjang bisa berat dan lama.
