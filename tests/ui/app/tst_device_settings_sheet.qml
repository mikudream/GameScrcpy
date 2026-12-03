import QtQuick
import QtTest
import GameScrcpy.App

Item {
    id: root

    width: 1000
    height: 800

    Item {
        id: host

        anchors.fill: parent
    }

    TestCase {
        id: test

        name: "DeviceSettingsSheet"
        when: windowShown

        property var sheet: null
        property var touchMethod: null

        function reset() {
            AppSettings.values = ({})
            AppSettings.overrides = ({})
            AppSettings.deviceValues = ({})
            AppSettings.globalWrites = 0
            AppSettings.deviceWrites = 0
            SettingsCatalog.searching = false
            SettingsCatalog.query = ""
            SettingsCatalog.hits = ({})
            SettingsCatalog.entries = ({
                "touch.method": { title: "Touch method", description: "",
                                  choices: ["inject", "uhid", "aoa", "none"], defaultValue: "inject",
                                  perDevice: true },
                "video.displayId": { title: "Display", description: "", kind: "integer",
                                     minimum: 0, maximum: 65535, defaultValue: 65535, perDevice: true }
            })
            SettingsCatalog.extensionGroups = []
            DeviceManager.sorted.clear()
            DeviceManager.phones = [{
                serial: "aid:1",
                displays: [{ id: 0, width: 1080, height: 2400, rotation: 0 },
                           { id: 2, width: 1080, height: 1920, rotation: 1 }]
            }]
        }

        function makeSheet(): var {
            const component = Qt.createComponent(Qt.resolvedUrl("../../../src/app/qml/DeviceSettingsSheet.qml"))
            compare(component.status, Component.Ready, component.errorString())
            const item = component.createObject(host)
            verify(item !== null)
            return item
        }

        function init() {
            failOnWarning(/.?/)
            test.reset()
            test.sheet = test.makeSheet()
            test.sheet.show("aid:1", "Pixel 8", "SER")
            tryVerify(() => test.sheet.opened)
            test.touchMethod = findChild(test.sheet, "phoneTouchMethod")
            verify(test.touchMethod !== null)
        }

        function test_R12_deviceDisplaySelectionWritesThePhoneOverride() {
            const setting = findChild(test.sheet, "phoneVideoDisplay")
            verify(setting !== null)
            verify(setting.visible)
            compare(setting.scopeDevice, "aid:1")
            compare(setting.searched, false)
            compare(setting.displays.length, 2)

            const select = findChild(setting, "videoDisplaySelect")
            verify(select !== null)
            compare(select.model, ["Automatic (prefer RedmiKPad virtual display)", "Main display", "Display 2 · 1920 × 1080"])
            select.activated(2)
            compare(AppSettings.deviceValues["aid:1/video.displayId"], 2)
            compare(AppSettings.deviceWrites, 1)
            compare(AppSettings.globalWrites, 0)
        }

        function test_R12_displayListRefreshDoesNotKeepStaleNumbers_data() {
            return [{ tag: "details", signal: "detailsChanged" },
                    { tag: "reconnect", signal: "dataChanged" }]
        }

        function test_R12_displayListRefreshDoesNotKeepStaleNumbers(data) {
            const setting = findChild(test.sheet, "phoneVideoDisplay")
            verify(setting !== null)
            DeviceManager.phones = [{
                serial: "aid:1",
                displays: [{ id: 0, width: 1440, height: 2560, rotation: 0 },
                           { id: 7, width: 1200, height: 2000, rotation: 0 }]
            }]
            if (data.signal === "detailsChanged")
                DeviceManager.detailsChanged()
            else
                DeviceManager.dataChanged()
            tryCompare(setting, "displays", DeviceManager.phones[0].displays)
            const select = findChild(setting, "videoDisplaySelect")
            compare(select.model, ["Automatic (prefer RedmiKPad virtual display)", "Main display", "Display 7 · 2000 × 1200"])
            compare(AppSettings.deviceWrites, 0)

            select.activated(2)

            compare(AppSettings.deviceValues["aid:1/video.displayId"], 7)
            compare(AppSettings.deviceWrites, 1)
            compare(AppSettings.globalWrites, 0)
        }

        function cleanup() {
            test.sheet.destroy()
            test.sheet = null
            test.touchMethod = null
            DeviceManager.phones = []
        }

        function test_R12_thePhoneSheetConfirmsAoaLikeTheSettingsPage() {
            compare(test.touchMethod.confirmFirst, ["aoa"])

            test.touchMethod.confirmationWanted("aoa")

            const bar = findChild(test.sheet, "phoneAoaConfirm")
            verify(bar !== null)
            tryVerify(() => bar.visible)
            compare(AppSettings.deviceWrites, 0)
        }

        function test_R12_acceptingTheAoaNoticeWritesTheDeviceValue() {
            test.touchMethod.confirmationWanted("aoa")

            const bar = findChild(test.sheet, "phoneAoaConfirm")
            tryVerify(() => bar.visible)
            verify(waitForRendering(bar))
            const use = findChild(bar, "action")
            verify(use !== null)
            mouseClick(use)

            compare(AppSettings.deviceWrites, 1)
            compare(AppSettings.deviceValues["aid:1/touch.method"], "aoa")
            compare(AppSettings.deviceValues["aid:1/touch.extension"], "")
            tryVerify(() => !bar.visible)
        }

        function test_R12_keepingTheCurrentMethodClosesTheNoticeWithoutWriting() {
            test.touchMethod.confirmationWanted("aoa")

            const bar = findChild(test.sheet, "phoneAoaConfirm")
            tryVerify(() => bar.visible)
            verify(waitForRendering(bar))
            const keep = findChild(test.sheet, "phoneAoaCancel")
            verify(keep !== null)
            mouseClick(keep)

            compare(AppSettings.deviceWrites, 0)
            tryVerify(() => !bar.visible)
        }
    }
}
