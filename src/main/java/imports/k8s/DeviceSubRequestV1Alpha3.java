package imports.k8s;

/**
 * DeviceSubRequest describes a request for device provided in the claim.spec.devices.requests[].firstAvailable array. Each is typically a request for a single resource like a device, but can also ask for several identical devices.
 * <p>
 * DeviceSubRequest is similar to Request, but doesn't expose the AdminAccess or FirstAvailable fields, as those can only be set on the top-level request. AdminAccess is not supported for requests with a prioritized list, and recursive FirstAvailable fields are not supported.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.978Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.DeviceSubRequestV1Alpha3")
@software.amazon.jsii.Jsii.Proxy(DeviceSubRequestV1Alpha3.Jsii$Proxy.class)
public interface DeviceSubRequestV1Alpha3 extends software.amazon.jsii.JsiiSerializable {

    /**
     * DeviceClassName references a specific DeviceClass, which can define additional configuration and selectors to be inherited by this subrequest.
     * <p>
     * A class is required. Which classes are available depends on the cluster.
     * <p>
     * Administrators may use this to restrict which devices may get requested by only installing classes with selectors for permitted devices. If users are free to request anything without restrictions, then administrators can create an empty DeviceClass for users to reference.
     */
    @org.jetbrains.annotations.NotNull java.lang.String getDeviceClassName();

    /**
     * Name can be used to reference this subrequest in the list of constraints or the list of configurations for the claim.
     * <p>
     * References must use the format <main request>/<subrequest>.
     * <p>
     * Must be a DNS label.
     */
    @org.jetbrains.annotations.NotNull java.lang.String getName();

    /**
     * AllocationMode and its related fields define how devices are allocated to satisfy this request. Supported values are:.
     * <p>
     * <ul>
     * <li>ExactCount: This request is for a specific number of devices.
     * This is the default. The exact number is provided in the
     * count field.</li>
     * <li>All: This request is for all of the matching devices in a pool.
     * Allocation will fail if some devices are already allocated,
     * unless adminAccess is requested.</li>
     * </ul>
     * <p>
     * If AllocationMode is not specified, the default mode is ExactCount. If the mode is ExactCount and count is not specified, the default count is one. Any other requests must specify this field.
     * <p>
     * More modes may get added in the future. Clients must refuse to handle requests with unknown modes.
     */
    default @org.jetbrains.annotations.Nullable java.lang.String getAllocationMode() {
        return null;
    }

    /**
     * Count is used only when the count mode is "ExactCount".
     * <p>
     * Must be greater than zero. If AllocationMode is ExactCount and this field is not specified, the default is one.
     */
    default @org.jetbrains.annotations.Nullable java.lang.Number getCount() {
        return null;
    }

    /**
     * Selectors define criteria which must be satisfied by a specific device in order for that device to be considered for this request.
     * <p>
     * All selectors must be satisfied for a device to be considered.
     */
    default @org.jetbrains.annotations.Nullable java.util.List<imports.k8s.DeviceSelectorV1Alpha3> getSelectors() {
        return null;
    }

    /**
     * If specified, the request's tolerations.
     * <p>
     * Tolerations for NoSchedule are required to allocate a device which has a taint with that effect. The same applies to NoExecute.
     * <p>
     * In addition, should any of the allocated devices get tainted with NoExecute after allocation and that effect is not tolerated, then all pods consuming the ResourceClaim get deleted to evict them. The scheduler will not let new pods reserve the claim while it has these tainted devices. Once all pods are evicted, the claim will get deallocated.
     * <p>
     * The maximum number of tolerations is 16.
     * <p>
     * This is an alpha field and requires enabling the DRADeviceTaints feature gate.
     */
    default @org.jetbrains.annotations.Nullable java.util.List<imports.k8s.DeviceTolerationV1Alpha3> getTolerations() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link DeviceSubRequestV1Alpha3}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link DeviceSubRequestV1Alpha3}
     */
    public static final class Builder implements software.amazon.jsii.Builder<DeviceSubRequestV1Alpha3> {
        java.lang.String deviceClassName;
        java.lang.String name;
        java.lang.String allocationMode;
        java.lang.Number count;
        java.util.List<imports.k8s.DeviceSelectorV1Alpha3> selectors;
        java.util.List<imports.k8s.DeviceTolerationV1Alpha3> tolerations;

        /**
         * Sets the value of {@link DeviceSubRequestV1Alpha3#getDeviceClassName}
         * @param deviceClassName DeviceClassName references a specific DeviceClass, which can define additional configuration and selectors to be inherited by this subrequest. This parameter is required.
         *                        A class is required. Which classes are available depends on the cluster.
         *                        <p>
         *                        Administrators may use this to restrict which devices may get requested by only installing classes with selectors for permitted devices. If users are free to request anything without restrictions, then administrators can create an empty DeviceClass for users to reference.
         * @return {@code this}
         */
        public Builder deviceClassName(java.lang.String deviceClassName) {
            this.deviceClassName = deviceClassName;
            return this;
        }

        /**
         * Sets the value of {@link DeviceSubRequestV1Alpha3#getName}
         * @param name Name can be used to reference this subrequest in the list of constraints or the list of configurations for the claim. This parameter is required.
         *             References must use the format <main request>/<subrequest>.
         *             <p>
         *             Must be a DNS label.
         * @return {@code this}
         */
        public Builder name(java.lang.String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the value of {@link DeviceSubRequestV1Alpha3#getAllocationMode}
         * @param allocationMode AllocationMode and its related fields define how devices are allocated to satisfy this request. Supported values are:.
         *                       <ul>
         *                       <li>ExactCount: This request is for a specific number of devices.
         *                       This is the default. The exact number is provided in the
         *                       count field.</li>
         *                       <li>All: This request is for all of the matching devices in a pool.
         *                       Allocation will fail if some devices are already allocated,
         *                       unless adminAccess is requested.</li>
         *                       </ul>
         *                       <p>
         *                       If AllocationMode is not specified, the default mode is ExactCount. If the mode is ExactCount and count is not specified, the default count is one. Any other requests must specify this field.
         *                       <p>
         *                       More modes may get added in the future. Clients must refuse to handle requests with unknown modes.
         * @return {@code this}
         */
        public Builder allocationMode(java.lang.String allocationMode) {
            this.allocationMode = allocationMode;
            return this;
        }

        /**
         * Sets the value of {@link DeviceSubRequestV1Alpha3#getCount}
         * @param count Count is used only when the count mode is "ExactCount".
         *              Must be greater than zero. If AllocationMode is ExactCount and this field is not specified, the default is one.
         * @return {@code this}
         */
        public Builder count(java.lang.Number count) {
            this.count = count;
            return this;
        }

        /**
         * Sets the value of {@link DeviceSubRequestV1Alpha3#getSelectors}
         * @param selectors Selectors define criteria which must be satisfied by a specific device in order for that device to be considered for this request.
         *                  All selectors must be satisfied for a device to be considered.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder selectors(java.util.List<? extends imports.k8s.DeviceSelectorV1Alpha3> selectors) {
            this.selectors = (java.util.List<imports.k8s.DeviceSelectorV1Alpha3>)selectors;
            return this;
        }

        /**
         * Sets the value of {@link DeviceSubRequestV1Alpha3#getTolerations}
         * @param tolerations If specified, the request's tolerations.
         *                    Tolerations for NoSchedule are required to allocate a device which has a taint with that effect. The same applies to NoExecute.
         *                    <p>
         *                    In addition, should any of the allocated devices get tainted with NoExecute after allocation and that effect is not tolerated, then all pods consuming the ResourceClaim get deleted to evict them. The scheduler will not let new pods reserve the claim while it has these tainted devices. Once all pods are evicted, the claim will get deallocated.
         *                    <p>
         *                    The maximum number of tolerations is 16.
         *                    <p>
         *                    This is an alpha field and requires enabling the DRADeviceTaints feature gate.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder tolerations(java.util.List<? extends imports.k8s.DeviceTolerationV1Alpha3> tolerations) {
            this.tolerations = (java.util.List<imports.k8s.DeviceTolerationV1Alpha3>)tolerations;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link DeviceSubRequestV1Alpha3}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public DeviceSubRequestV1Alpha3 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link DeviceSubRequestV1Alpha3}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements DeviceSubRequestV1Alpha3 {
        private final java.lang.String deviceClassName;
        private final java.lang.String name;
        private final java.lang.String allocationMode;
        private final java.lang.Number count;
        private final java.util.List<imports.k8s.DeviceSelectorV1Alpha3> selectors;
        private final java.util.List<imports.k8s.DeviceTolerationV1Alpha3> tolerations;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.deviceClassName = software.amazon.jsii.Kernel.get(this, "deviceClassName", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.name = software.amazon.jsii.Kernel.get(this, "name", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.allocationMode = software.amazon.jsii.Kernel.get(this, "allocationMode", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.count = software.amazon.jsii.Kernel.get(this, "count", software.amazon.jsii.NativeType.forClass(java.lang.Number.class));
            this.selectors = software.amazon.jsii.Kernel.get(this, "selectors", software.amazon.jsii.NativeType.listOf(software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceSelectorV1Alpha3.class)));
            this.tolerations = software.amazon.jsii.Kernel.get(this, "tolerations", software.amazon.jsii.NativeType.listOf(software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceTolerationV1Alpha3.class)));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        @SuppressWarnings("unchecked")
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.deviceClassName = java.util.Objects.requireNonNull(builder.deviceClassName, "deviceClassName is required");
            this.name = java.util.Objects.requireNonNull(builder.name, "name is required");
            this.allocationMode = builder.allocationMode;
            this.count = builder.count;
            this.selectors = (java.util.List<imports.k8s.DeviceSelectorV1Alpha3>)builder.selectors;
            this.tolerations = (java.util.List<imports.k8s.DeviceTolerationV1Alpha3>)builder.tolerations;
        }

        @Override
        public final java.lang.String getDeviceClassName() {
            return this.deviceClassName;
        }

        @Override
        public final java.lang.String getName() {
            return this.name;
        }

        @Override
        public final java.lang.String getAllocationMode() {
            return this.allocationMode;
        }

        @Override
        public final java.lang.Number getCount() {
            return this.count;
        }

        @Override
        public final java.util.List<imports.k8s.DeviceSelectorV1Alpha3> getSelectors() {
            return this.selectors;
        }

        @Override
        public final java.util.List<imports.k8s.DeviceTolerationV1Alpha3> getTolerations() {
            return this.tolerations;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            data.set("deviceClassName", om.valueToTree(this.getDeviceClassName()));
            data.set("name", om.valueToTree(this.getName()));
            if (this.getAllocationMode() != null) {
                data.set("allocationMode", om.valueToTree(this.getAllocationMode()));
            }
            if (this.getCount() != null) {
                data.set("count", om.valueToTree(this.getCount()));
            }
            if (this.getSelectors() != null) {
                data.set("selectors", om.valueToTree(this.getSelectors()));
            }
            if (this.getTolerations() != null) {
                data.set("tolerations", om.valueToTree(this.getTolerations()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.DeviceSubRequestV1Alpha3"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            DeviceSubRequestV1Alpha3.Jsii$Proxy that = (DeviceSubRequestV1Alpha3.Jsii$Proxy) o;

            if (!deviceClassName.equals(that.deviceClassName)) return false;
            if (!name.equals(that.name)) return false;
            if (this.allocationMode != null ? !this.allocationMode.equals(that.allocationMode) : that.allocationMode != null) return false;
            if (this.count != null ? !this.count.equals(that.count) : that.count != null) return false;
            if (this.selectors != null ? !this.selectors.equals(that.selectors) : that.selectors != null) return false;
            return this.tolerations != null ? this.tolerations.equals(that.tolerations) : that.tolerations == null;
        }

        @Override
        public final int hashCode() {
            int result = this.deviceClassName.hashCode();
            result = 31 * result + (this.name.hashCode());
            result = 31 * result + (this.allocationMode != null ? this.allocationMode.hashCode() : 0);
            result = 31 * result + (this.count != null ? this.count.hashCode() : 0);
            result = 31 * result + (this.selectors != null ? this.selectors.hashCode() : 0);
            result = 31 * result + (this.tolerations != null ? this.tolerations.hashCode() : 0);
            return result;
        }
    }
}
