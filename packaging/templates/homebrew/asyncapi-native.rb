class AsyncapiNative < Formula
  desc "AsyncAPI CLI: validate, bundle, diff, and generate models and code"
  homepage "https://github.com/asyncapi/asyncapi-tools-kmp"
  version "{{version}}"
  license "Apache-2.0"

  on_macos do
    depends_on arch: :arm64
    on_arm do
      url "{{url:macos-arm64}}"
      sha256 "{{sha256:macos-arm64}}"
    end
  end

  on_linux do
    on_intel do
      url "{{url:linux-x64}}"
      sha256 "{{sha256:linux-x64}}"
    end
    on_arm do
      url "{{url:linux-arm64}}"
      sha256 "{{sha256:linux-arm64}}"
    end
  end

  conflicts_with "asyncapi", because: "both install an `asyncapi` executable"

  def install
    bin.install "asyncapi"
  end

  test do
    (testpath/"asyncapi.yml").write <<~YAML
      asyncapi: 3.0.0
      info: { title: Test, version: 1.0.0 }
    YAML
    system bin/"asyncapi", "validate", "asyncapi.yml"
  end
end
