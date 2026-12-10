name: Generate Permanent Keystore

on:
  workflow_dispatch:

jobs:
  keygen:
    runs-on: ubuntu-latest
    steps:
      - name: Create Keystore and Base64
        run: |
          keytool -genkeypair -v \
            -keystore adwuma-release.keystore \
            -alias adwuma_key \
            -keyalg RSA \
            -keysize 2048 \
            -validity 10000 \
            -storepass Adwuma2026! \
            -keypass Adwuma2026! \
            -dname "CN=KSP, OU=IT, O=Adwuma, L=Accra, ST=Greater Accra, C=GH"
          base64 -w 0 adwuma-release.keystore > keystore_base64.txt

      - name: Upload Keystore Secret Text
        uses: actions/upload-artifact@v4
        with:
          name: Signing-Keystore-Backup
          path: |
            adwuma-release.keystore
            keystore_base64.txt
