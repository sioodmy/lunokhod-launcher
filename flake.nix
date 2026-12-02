{
  description = "Lunokhod Launcher - Material 3 Expressive Niagara-inspired Android Launcher";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";
  };

  outputs = {
    self,
    nixpkgs,
  }: let
    systems = [
      "aarch64-linux"
      "x86_64-linux"
    ];
    forEachSystem = f: nixpkgs.lib.genAttrs systems (system: f system);
  in {
    devShells = forEachSystem (system: let
      pkgs = import nixpkgs {
        inherit system;
        config = {
          allowUnfree = true;
          android_sdk.accept_license = true;
        };
      };

      # Pull prebuilt x86_64-linux runtime libs from binary cache (instant, zero cross-gcc build)
      # so qemu-user binfmt can execute x86_64 aapt2 cleanly on aarch64-linux hosts.
      pkgsX86 = import nixpkgs {
        system = "x86_64-linux";
      };

      androidComposition = pkgs.androidenv.composeAndroidPackages {
        cmdLineToolsVersion = "latest";
        platformToolsVersion = "latest";
        platformVersions = ["36"];
        buildToolsVersions = ["36.0.0" "35.0.0"];
        includeEmulator = false;
        includeCmake = false;
        includeNDK = false;
      };

      sdk = androidComposition.androidsdk;

      x86Sysroot = pkgs.runCommand "x86-sysroot" {} ''
        mkdir -p $out/lib64 $out/lib $out/usr/lib
        cp -L ${pkgsX86.glibc}/lib/ld-linux-x86-64.so.2 $out/lib64/
        for lib in libc.so.6 libm.so.6 libpthread.so.0 libdl.so.2 librt.so.1; do
          cp -L ${pkgsX86.glibc}/lib/$lib $out/lib64/
        done
        cp -L ${pkgsX86.zlib}/lib/libz.so.1 $out/lib64/
        cp -L ${pkgsX86.stdenv.cc.cc.lib}/lib/libstdc++.so.6 $out/lib64/libstdc++.so.6
        for f in $out/lib64/*; do
          b=$(basename "$f")
          ln -s ../lib64/$b $out/lib/$b
          ln -s ../../lib64/$b $out/usr/lib/$b
        done
      '';
    in {
      default = pkgs.mkShell {
        packages = [
          pkgs.jdk17
          pkgs.android-tools
          sdk
        ];

        ANDROID_HOME = "${sdk}/libexec/android-sdk";
        ANDROID_SDK_ROOT = "${sdk}/libexec/android-sdk";
        JAVA_HOME = "${pkgs.jdk17}";
        QEMU_LD_PREFIX =
          if system == "aarch64-linux"
          then "${x86Sysroot}"
          else "";
      };
    });
  };
}
