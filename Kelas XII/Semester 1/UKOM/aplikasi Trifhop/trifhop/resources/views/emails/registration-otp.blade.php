<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <title>Kode Verifikasi Trifhop</title>
</head>
<body style="margin:0;padding:0;background-color:#0f1723;font-family:Arial,Helvetica,sans-serif;">
    <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="background-color:#0f1723;padding:32px 16px;">
        <tr>
            <td align="center">
                <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="max-width:520px;background-color:#ffffff;border-radius:16px;overflow:hidden;">
                    <tr>
                        <td style="background-color:#137fec;padding:24px 32px;">
                            <h1 style="margin:0;color:#ffffff;font-size:24px;letter-spacing:1px;">TRIFHOP</h1>
                        </td>
                    </tr>
                    <tr>
                        <td style="padding:32px;">
                            <p style="margin:0 0 16px;color:#1f2937;font-size:16px;">Halo <strong>{{ $name }}</strong>,</p>
                            <p style="margin:0 0 24px;color:#4b5563;font-size:14px;line-height:1.6;">
                                Terima kasih telah mendaftar di Trifhop. Gunakan kode verifikasi berikut untuk menyelesaikan registrasi akun Anda:
                            </p>
                            <div style="text-align:center;margin:0 0 24px;">
                                <span style="display:inline-block;letter-spacing:10px;padding:16px 24px;background-color:#f1f5f9;border-radius:12px;color:#0f1723;font-size:32px;font-weight:bold;font-family:'Courier New',monospace;">{{ $code }}</span>
                            </div>
                            <p style="margin:0 0 16px;color:#4b5563;font-size:14px;line-height:1.6;">
                                Kode ini berlaku selama <strong>{{ $expiresInMinutes }} menit</strong> sejak email dikirim. Jangan bagikan kode ini kepada siapa pun.
                            </p>
                            <p style="margin:0;color:#6b7280;font-size:13px;line-height:1.6;">
                                Jika Anda tidak merasa mendaftar di Trifhop, abaikan email ini.
                            </p>
                        </td>
                    </tr>
                    <tr>
                        <td style="background-color:#f8fafc;padding:20px 32px;border-top:1px solid #e5e7eb;">
                            <p style="margin:0;color:#94a3b8;font-size:12px;text-align:center;">
                                &copy; {{ date('Y') }} Trifhop. Premium Thrift Experience.
                            </p>
                        </td>
                    </tr>
                </table>
            </td>
        </tr>
    </table>
</body>
</html>
