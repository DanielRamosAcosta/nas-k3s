package imports.k8s;

/**
 * DeviceTaintRuleSpec specifies the selector and one taint.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.979Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.DeviceTaintRuleSpecV1Alpha3")
@software.amazon.jsii.Jsii.Proxy(DeviceTaintRuleSpecV1Alpha3.Jsii$Proxy.class)
public interface DeviceTaintRuleSpecV1Alpha3 extends software.amazon.jsii.JsiiSerializable {

    /**
     * The taint that gets applied to matching devices.
     */
    @org.jetbrains.annotations.NotNull imports.k8s.DeviceTaintV1Alpha3 getTaint();

    /**
     * DeviceSelector defines which device(s) the taint is applied to.
     * <p>
     * All selector criteria must be satified for a device to match. The empty selector matches all devices. Without a selector, no devices are matches.
     */
    default @org.jetbrains.annotations.Nullable imports.k8s.DeviceTaintSelectorV1Alpha3 getDeviceSelector() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link DeviceTaintRuleSpecV1Alpha3}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link DeviceTaintRuleSpecV1Alpha3}
     */
    public static final class Builder implements software.amazon.jsii.Builder<DeviceTaintRuleSpecV1Alpha3> {
        imports.k8s.DeviceTaintV1Alpha3 taint;
        imports.k8s.DeviceTaintSelectorV1Alpha3 deviceSelector;

        /**
         * Sets the value of {@link DeviceTaintRuleSpecV1Alpha3#getTaint}
         * @param taint The taint that gets applied to matching devices. This parameter is required.
         * @return {@code this}
         */
        public Builder taint(imports.k8s.DeviceTaintV1Alpha3 taint) {
            this.taint = taint;
            return this;
        }

        /**
         * Sets the value of {@link DeviceTaintRuleSpecV1Alpha3#getDeviceSelector}
         * @param deviceSelector DeviceSelector defines which device(s) the taint is applied to.
         *                       All selector criteria must be satified for a device to match. The empty selector matches all devices. Without a selector, no devices are matches.
         * @return {@code this}
         */
        public Builder deviceSelector(imports.k8s.DeviceTaintSelectorV1Alpha3 deviceSelector) {
            this.deviceSelector = deviceSelector;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link DeviceTaintRuleSpecV1Alpha3}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public DeviceTaintRuleSpecV1Alpha3 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link DeviceTaintRuleSpecV1Alpha3}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements DeviceTaintRuleSpecV1Alpha3 {
        private final imports.k8s.DeviceTaintV1Alpha3 taint;
        private final imports.k8s.DeviceTaintSelectorV1Alpha3 deviceSelector;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.taint = software.amazon.jsii.Kernel.get(this, "taint", software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceTaintV1Alpha3.class));
            this.deviceSelector = software.amazon.jsii.Kernel.get(this, "deviceSelector", software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceTaintSelectorV1Alpha3.class));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.taint = java.util.Objects.requireNonNull(builder.taint, "taint is required");
            this.deviceSelector = builder.deviceSelector;
        }

        @Override
        public final imports.k8s.DeviceTaintV1Alpha3 getTaint() {
            return this.taint;
        }

        @Override
        public final imports.k8s.DeviceTaintSelectorV1Alpha3 getDeviceSelector() {
            return this.deviceSelector;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            data.set("taint", om.valueToTree(this.getTaint()));
            if (this.getDeviceSelector() != null) {
                data.set("deviceSelector", om.valueToTree(this.getDeviceSelector()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.DeviceTaintRuleSpecV1Alpha3"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            DeviceTaintRuleSpecV1Alpha3.Jsii$Proxy that = (DeviceTaintRuleSpecV1Alpha3.Jsii$Proxy) o;

            if (!taint.equals(that.taint)) return false;
            return this.deviceSelector != null ? this.deviceSelector.equals(that.deviceSelector) : that.deviceSelector == null;
        }

        @Override
        public final int hashCode() {
            int result = this.taint.hashCode();
            result = 31 * result + (this.deviceSelector != null ? this.deviceSelector.hashCode() : 0);
            return result;
        }
    }
}
