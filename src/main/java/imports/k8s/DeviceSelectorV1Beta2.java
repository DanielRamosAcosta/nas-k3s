package imports.k8s;

/**
 * DeviceSelector must have exactly one field set.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.978Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.DeviceSelectorV1Beta2")
@software.amazon.jsii.Jsii.Proxy(DeviceSelectorV1Beta2.Jsii$Proxy.class)
public interface DeviceSelectorV1Beta2 extends software.amazon.jsii.JsiiSerializable {

    /**
     * CEL contains a CEL expression for selecting a device.
     */
    default @org.jetbrains.annotations.Nullable imports.k8s.CelDeviceSelectorV1Beta2 getCel() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link DeviceSelectorV1Beta2}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link DeviceSelectorV1Beta2}
     */
    public static final class Builder implements software.amazon.jsii.Builder<DeviceSelectorV1Beta2> {
        imports.k8s.CelDeviceSelectorV1Beta2 cel;

        /**
         * Sets the value of {@link DeviceSelectorV1Beta2#getCel}
         * @param cel CEL contains a CEL expression for selecting a device.
         * @return {@code this}
         */
        public Builder cel(imports.k8s.CelDeviceSelectorV1Beta2 cel) {
            this.cel = cel;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link DeviceSelectorV1Beta2}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public DeviceSelectorV1Beta2 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link DeviceSelectorV1Beta2}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements DeviceSelectorV1Beta2 {
        private final imports.k8s.CelDeviceSelectorV1Beta2 cel;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.cel = software.amazon.jsii.Kernel.get(this, "cel", software.amazon.jsii.NativeType.forClass(imports.k8s.CelDeviceSelectorV1Beta2.class));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.cel = builder.cel;
        }

        @Override
        public final imports.k8s.CelDeviceSelectorV1Beta2 getCel() {
            return this.cel;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            if (this.getCel() != null) {
                data.set("cel", om.valueToTree(this.getCel()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.DeviceSelectorV1Beta2"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            DeviceSelectorV1Beta2.Jsii$Proxy that = (DeviceSelectorV1Beta2.Jsii$Proxy) o;

            return this.cel != null ? this.cel.equals(that.cel) : that.cel == null;
        }

        @Override
        public final int hashCode() {
            int result = this.cel != null ? this.cel.hashCode() : 0;
            return result;
        }
    }
}
