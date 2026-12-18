# 签名说明 / Signing

本 Fork 的 Release APK（自 v0.2.0-zh6 起）使用维护者正式发布密钥签名。

- 密钥别名（alias）：`renjana`
- 证书：`CN=realadmin, O=Renjana zh fork, C=CN`，RSA 4096，有效期至 2056-12-10
- 证书 SHA-256 指纹：`97:1C:D7:EF:02:07:19:2E:80:99:0F:90:A3:34:26:9F:A9:9E:AD:3C:E4:15:D6:1B:FE:AA:00:3B:73:BB:45:BD`

密钥文件与密码由维护者离线备份保管，**不在本仓库中**。

## 重新打包时如何保持签名一致

1. 向维护者索取备份包（内含 `renjana-release.keystore` 与密码文件）。
2. 构建后用 apksigner 以该密钥签名（先 zipalign，再 sign）：

```bash
zipalign -f -p 4 app-release.apk aligned.apk
apksigner sign --ks renjana-release.keystore --ks-key-alias renjana \
  --ks-pass pass:<密码> --key-pass pass:<密码> --out signed.apk aligned.apk
apksigner verify --print-certs signed.apk
```

3. 核对输出的证书 SHA-256 指纹与上文一致，再发布。指纹不一致的包无法覆盖升级，不要发布。

---

Releases from v0.2.0-zh6 on are signed with the maintainer's release key
(alias `renjana`, cert SHA-256 fingerprint above). The keystore and its
password are backed up offline by the maintainer and are not in this repo.
To rebuild with a consistent signature, obtain the backup from the
maintainer, sign with apksigner as shown, and verify the fingerprint
matches before publishing.
