# Script Paket Submit

`paket-submit.ps1` membuat ZIP proyek yang aman dibagikan tanpa `.env`, cache, log,
`vendor`, `node_modules`, database runtime, atau build Android.

```powershell
powershell -ExecutionPolicy Bypass -File .\DOKUMENTASI\scripts\paket-submit.ps1
```

Opsi:

- `-IncludeVendor`: sertakan `vendor` agar langsung dapat dijalankan.
- `-IncludeDatabase`: sertakan `database/database.sqlite` demo.
- `-SkipApk`: jangan sertakan APK debug.
- `-Force`: timpa ZIP yang sudah ada.

File hasil default berada di `DOKUMENTASI/submission/`. Folder tersebut tidak disertakan
ke dalam ZIP. Baca [08-KEAMANAN-DAN-SUBMIT.md](../08-KEAMANAN-DAN-SUBMIT.md) untuk checklist
kredensial sebelum submit.
