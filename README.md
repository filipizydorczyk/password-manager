This password manager was created for personal use and I don't recommend to use it. It uses AES 256 as encryption algorythm and provides cli and anrdoid application.

<div style="display: flex">
    <img src="./_screenshots/dark_01_main.png" alt="dark 01_main" width="200px" height="auto">
    <img src="./_screenshots/dark_02_settings.png" alt="dark 02_settings" width="200px" height="auto">
    <img src="./_screenshots/dark_03_new_password.png" alt="dark 03_new_password" width="200px" height="auto">
    <img src="./_screenshots/dark_04_password_detail.png" alt="dark 04_password_detail" width="200px" height="auto">
    <img src="./_screenshots/dark_05_edit_password.png" alt="dark 05_edit_password" width="200px" height="auto">
    <img src="./_screenshots/dark_06_share_qr.png" alt="dark 06_share_qr" width="200px" height="auto">
    <img src="./_screenshots/dark_07_delete_warning.png" alt="dark 07_delete_warning" width="200px" height="auto">
    <img src="./_screenshots/dark_08_replace_key_warning.png" alt="dark 08_replace_key_warning" width="200px" height="auto">
    <img src="./_screenshots/dark_09_auth_fingerprint.png" alt="dark 09_auth_fingerprint" width="200px" height="auto">
    <img src="./_screenshots/dark_10_auth_pin.png" alt="dark 10_auth_pin" width="200px" height="auto">
</div>

<div style="display: flex">
    <img src="./_screenshots/light_01_main.png" alt="light 01_main" width="200px" height="auto">
    <img src="./_screenshots/light_02_settings.png" alt="light 02_settings" width="200px" height="auto">
    <img src="./_screenshots/light_03_new_password.png" alt="light 03_new_password" width="200px" height="auto">
    <img src="./_screenshots/light_04_password_detail.png" alt="light 04_password_detail" width="200px" height="auto">
    <img src="./_screenshots/light_05_edit_password.png" alt="light 05_edit_password" width="200px" height="auto">
    <img src="./_screenshots/light_06_share_qr.png" alt="light 06_share_qr" width="200px" height="auto">
    <img src="./_screenshots/light_07_delete_warning.png" alt="light 07_delete_warning" width="200px" height="auto">
    <img src="./_screenshots/light_08_replace_key_warning.png" alt="light 08_replace_key_warning" width="200px" height="auto">
    <img src="./_screenshots/light_09_auth_fingerprint.png" alt="light 09_auth_fingerprint" width="200px" height="auto">
    <img src="./_screenshots/light_10_auth_pin.png" alt="light 10_auth_pin" width="200px" height="auto">
</div>

```sh
 ➜ cli (master) ✏️  node ./api.js help

        Available commands:
          app add <name> <password>   - Add a new password
          app del <name>              - Delete a password
          app key gen                 - Generate a random key
          app key get                 - Get the generated key (path)
          app get <name>              - Get password (if empty it lists them)
          app cfg <path>              - Sets vault path
          app gen                     - Generate password
          app help                    - Show this help message
```

Both apps can work in parralel if vaults are synced by external software and use the same key file.

There is aslso a web app. Its very simple I definetly do not recommend to use it in exposed network. Security was not a priority here and I will only be using it in internal network and thats the only reason why I developed that. I would spend more time on making it secure if that was not a case

![](./_screenshots/Screenshot%20From%202026-04-21%2016-45-10.png)
![](./_screenshots/Screenshot%20From%202026-04-21%2016-45-42.png)
![](./_screenshots/Screenshot%20From%202026-04-21%2016-46-09.png)

This app is secured with PIN env variable you provide on the start of server application. See docker compose to know how to deploy it.