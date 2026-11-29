package imports.k8s;

/**
 * DeviceClassSpec is used in a [DeviceClass] to define what can be allocated and how to configure it.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.976Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.DeviceClassSpecV1Alpha3")
@software.amazon.jsii.Jsii.Proxy(DeviceClassSpecV1Alpha3.Jsii$Proxy.class)
public interface DeviceClassSpecV1Alpha3 extends software.amazon.jsii.JsiiSerializable {

    /**
     * Config defines configuration parameters that apply to each device that is claimed via this class.
     * <p>
     * Some classses may potentially be satisfied by multiple drivers, so each instance of a vendor configuration applies to exactly one driver.
     * <p>
     * They are passed to the driver, but are not considered while allocating the claim.
     */
    default @org.jetbrains.annotations.Nullable java.util.List<imports.k8s.DeviceClassConfigurationV1Alpha3> getConfig() {
        return null;
    }

    /**
     * Each selector must be satisfied by a device which is claimed via this class.
     */
    default @org.jetbrains.annotations.Nullable java.util.List<imports.k8s.DeviceSelectorV1Alpha3> getSelectors() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link DeviceClassSpecV1Alpha3}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link DeviceClassSpecV1Alpha3}
     */
    public static final class Builder implements software.amazon.jsii.Builder<DeviceClassSpecV1Alpha3> {
        java.util.List<imports.k8s.DeviceClassConfigurationV1Alpha3> config;
        java.util.List<imports.k8s.DeviceSelectorV1Alpha3> selectors;

        /**
         * Sets the value of {@link DeviceClassSpecV1Alpha3#getConfig}
         * @param config Config defines configuration parameters that apply to each device that is claimed via this class.
         *               Some classses may potentially be satisfied by multiple drivers, so each instance of a vendor configuration applies to exactly one driver.
         *               <p>
         *               They are passed to the driver, but are not considered while allocating the claim.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder config(java.util.List<? extends imports.k8s.DeviceClassConfigurationV1Alpha3> config) {
            this.config = (java.util.List<imports.k8s.DeviceClassConfigurationV1Alpha3>)config;
            return this;
        }

        /**
         * Sets the value of {@link DeviceClassSpecV1Alpha3#getSelectors}
         * @param selectors Each selector must be satisfied by a device which is claimed via this class.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder selectors(java.util.List<? extends imports.k8s.DeviceSelectorV1Alpha3> selectors) {
            this.selectors = (java.util.List<imports.k8s.DeviceSelectorV1Alpha3>)selectors;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link DeviceClassSpecV1Alpha3}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public DeviceClassSpecV1Alpha3 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link DeviceClassSpecV1Alpha3}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements DeviceClassSpecV1Alpha3 {
        private final java.util.List<imports.k8s.DeviceClassConfigurationV1Alpha3> config;
        private final java.util.List<imports.k8s.DeviceSelectorV1Alpha3> selectors;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.config = software.amazon.jsii.Kernel.get(this, "config", software.amazon.jsii.NativeType.listOf(software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceClassConfigurationV1Alpha3.class)));
            this.selectors = software.amazon.jsii.Kernel.get(this, "selectors", software.amazon.jsii.NativeType.listOf(software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceSelectorV1Alpha3.class)));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        @SuppressWarnings("unchecked")
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.config = (java.util.List<imports.k8s.DeviceClassConfigurationV1Alpha3>)builder.config;
            this.selectors = (java.util.List<imports.k8s.DeviceSelectorV1Alpha3>)builder.selectors;
        }

        @Override
        public final java.util.List<imports.k8s.DeviceClassConfigurationV1Alpha3> getConfig() {
            return this.config;
        }

        @Override
        public final java.util.List<imports.k8s.DeviceSelectorV1Alpha3> getSelectors() {
            return this.selectors;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            if (this.getConfig() != null) {
                data.set("config", om.valueToTree(this.getConfig()));
            }
            if (this.getSelectors() != null) {
                data.set("selectors", om.valueToTree(this.getSelectors()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.DeviceClassSpecV1Alpha3"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            DeviceClassSpecV1Alpha3.Jsii$Proxy that = (DeviceClassSpecV1Alpha3.Jsii$Proxy) o;

            if (this.config != null ? !this.config.equals(that.config) : that.config != null) return false;
            return this.selectors != null ? this.selectors.equals(that.selectors) : that.selectors == null;
        }

        @Override
        public final int hashCode() {
            int result = this.config != null ? this.config.hashCode() : 0;
            result = 31 * result + (this.selectors != null ? this.selectors.hashCode() : 0);
            return result;
        }
    }
}
