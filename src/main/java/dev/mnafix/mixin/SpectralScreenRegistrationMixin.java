package dev.mnafix.mixin;

import com.mna.gui.GuiInit;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * SPECTRAL_ANVIL / SPECTRAL_STONECUTTER の vanilla 画面登録。
 *
 * MenuScreens.register(MenuType, ScreenConstructor) は dev 環境では private で、
 * 直接呼び出しは FMLClientSetupEvent で IllegalAccessError になる
 * (2026-12-22 sister-c E2 FAIL、production では AT で公開化される可能性あり)。
 * dev/production 両対応のため、register 呼び出しは反射 setAccessible 経由にする。
 * ContainerInit 側も反射で引くので、LC 変換後の型名・保持型
 * (DeferredHolder / Supplier 等) にコンパイル時依存しない。
 */
@Mixin(GuiInit.class)
public class SpectralScreenRegistrationMixin {

    @Inject(method = "onClientSetupEvent", at = @At("TAIL"))
    private static void mnafix$registerSpectralScreens(CallbackInfo ci) {
        // 画面登録は補助機能。片方が失敗しても他方と起動は継続する
        // (エラーログで分かる形にし、静かに握り潰さない)。
        registerOne("SPECTRAL_ANVIL", AnvilScreen.class);
        registerOne("SPECTRAL_STONECUTTER", StonecutterScreen.class);
    }

    private static void registerOne(String fieldName, Class<?> screenClass) {
        try {
            Method register = MenuScreens.class.getDeclaredMethod(
                    "register", MenuType.class, MenuScreens.ScreenConstructor.class);
            register.setAccessible(true);
            register.invoke(null, menuType(fieldName), screenConstructor(screenClass));
        } catch (Throwable e) {
            System.err.println("[mnafix] SPECTRAL screen registration skipped for "
                    + fieldName + ": " + e);
            e.printStackTrace();
        }
    }

    /** ContainerInit.<field>.get() を反射で取得する。クラス名候補を順に試す。 */
    private static Object menuType(String fieldName) throws ReflectiveOperationException {
        // 実FQCNはMnA jarクラス一覧で確認済み:
        // com/mna/gui/containers/ContainerInit.class
        // (SPECTRAL_ANVIL / SPECTRAL_STONECUTTER は RegistryObject<MenuType<...>>)
        String[] candidates = {
                "com.mna.gui.containers.ContainerInit",
        };
        ReflectiveOperationException last = null;
        for (String className : candidates) {
            try {
                Field field = Class.forName(className).getField(fieldName);
                Object holder = field.get(null);
                if (holder instanceof MenuType) {
                    return holder;
                }
                return holder.getClass().getMethod("get").invoke(holder);
            } catch (ReflectiveOperationException e) {
                last = e;
            }
        }
        throw last != null ? last : new ClassNotFoundException("ContainerInit");
    }

    /**
     * ScreenConstructor の実装を Proxy で作る。
     * AnvilScreen / StonecutterScreen のコンストラクタ
     * (menu, Inventory, Component) を反射で呼ぶため、
     * ジェネリクス不一致でコンパイルが落ちる心配がない。
     */
    private static Object screenConstructor(Class<?> screenClass) {
        return Proxy.newProxyInstance(
                SpectralScreenRegistrationMixin.class.getClassLoader(),
                new Class<?>[]{MenuScreens.ScreenConstructor.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "equals":
                            return proxy == (args == null ? null : args[0]);
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        case "toString":
                            return "mnafix SpectralScreenConstructor[" + screenClass.getSimpleName() + "]";
                        default:
                            break;
                    }
                    if ("create".equals(method.getName())) {
                        // menu 実型は ContainerSpectralAnvil 等のサブクラスなので、
                        // 引数型に代入可能なコンストラクタを探す (完全一致では当たらない)
                        for (java.lang.reflect.Constructor<?> ctor : screenClass.getConstructors()) {
                            Class<?>[] pt = ctor.getParameterTypes();
                            if (pt.length == 3
                                    && pt[0].isAssignableFrom(args[0].getClass())
                                    && pt[1].isAssignableFrom(args[1].getClass())
                                    && pt[2].isAssignableFrom(args[2].getClass())) {
                                return ctor.newInstance(args[0], args[1], args[2]);
                            }
                        }
                        throw new NoSuchMethodException(screenClass.getName() + " screen constructor");
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
    }
}
