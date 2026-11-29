package imports.k8s;

/**
 * Device represents one individual hardware instance that can be selected based on its attributes.
 * <p>
 * Besides the name, exactly one field must be set.
 */
@javax.annotation.Generated(value = "jsii-pacmak/1.143.0 (build bc8772e)", date = "2026-11-29T12:54:12.980Z")
@software.amazon.jsii.Jsii(module = imports.k8s.$Module.class, fqn = "k8s.DeviceV1Beta2")
@software.amazon.jsii.Jsii.Proxy(DeviceV1Beta2.Jsii$Proxy.class)
public interface DeviceV1Beta2 extends software.amazon.jsii.JsiiSerializable {

    /**
     * Name is unique identifier among all devices managed by the driver in the pool.
     * <p>
     * It must be a DNS label.
     */
    @org.jetbrains.annotations.NotNull java.lang.String getName();

    /**
     * AllNodes indicates that all nodes have access to the device.
     * <p>
     * Must only be set if Spec.PerDeviceNodeSelection is set to true. At most one of NodeName, NodeSelector and AllNodes can be set.
     */
    default @org.jetbrains.annotations.Nullable java.lang.Boolean getAllNodes() {
        return null;
    }

    /**
     * Attributes defines the set of attributes for this device.
     * <p>
     * The name of each attribute must be unique in that set.
     * <p>
     * The maximum number of attributes and capacities combined is 32.
     */
    default @org.jetbrains.annotations.Nullable java.util.Map<java.lang.String, imports.k8s.DeviceAttributeV1Beta2> getAttributes() {
        return null;
    }

    /**
     * Capacity defines the set of capacities for this device.
     * <p>
     * The name of each capacity must be unique in that set.
     * <p>
     * The maximum number of attributes and capacities combined is 32.
     */
    default @org.jetbrains.annotations.Nullable java.util.Map<java.lang.String, imports.k8s.DeviceCapacityV1Beta2> getCapacity() {
        return null;
    }

    /**
     * ConsumesCounters defines a list of references to sharedCounters and the set of counters that the device will consume from those counter sets.
     * <p>
     * There can only be a single entry per counterSet.
     * <p>
     * The total number of device counter consumption entries must be &lt;= 32. In addition, the total number in the entire ResourceSlice must be &lt;= 1024 (for example, 64 devices with 16 counters each).
     */
    default @org.jetbrains.annotations.Nullable java.util.List<imports.k8s.DeviceCounterConsumptionV1Beta2> getConsumesCounters() {
        return null;
    }

    /**
     * NodeName identifies the node where the device is available.
     * <p>
     * Must only be set if Spec.PerDeviceNodeSelection is set to true. At most one of NodeName, NodeSelector and AllNodes can be set.
     */
    default @org.jetbrains.annotations.Nullable java.lang.String getNodeName() {
        return null;
    }

    /**
     * NodeSelector defines the nodes where the device is available.
     * <p>
     * Must use exactly one term.
     * <p>
     * Must only be set if Spec.PerDeviceNodeSelection is set to true. At most one of NodeName, NodeSelector and AllNodes can be set.
     */
    default @org.jetbrains.annotations.Nullable imports.k8s.NodeSelector getNodeSelector() {
        return null;
    }

    /**
     * If specified, these are the driver-defined taints.
     * <p>
     * The maximum number of taints is 4.
     * <p>
     * This is an alpha field and requires enabling the DRADeviceTaints feature gate.
     */
    default @org.jetbrains.annotations.Nullable java.util.List<imports.k8s.DeviceTaintV1Beta2> getTaints() {
        return null;
    }

    /**
     * @return a {@link Builder} of {@link DeviceV1Beta2}
     */
    static Builder builder() {
        return new Builder();
    }
    /**
     * A builder for {@link DeviceV1Beta2}
     */
    public static final class Builder implements software.amazon.jsii.Builder<DeviceV1Beta2> {
        java.lang.String name;
        java.lang.Boolean allNodes;
        java.util.Map<java.lang.String, imports.k8s.DeviceAttributeV1Beta2> attributes;
        java.util.Map<java.lang.String, imports.k8s.DeviceCapacityV1Beta2> capacity;
        java.util.List<imports.k8s.DeviceCounterConsumptionV1Beta2> consumesCounters;
        java.lang.String nodeName;
        imports.k8s.NodeSelector nodeSelector;
        java.util.List<imports.k8s.DeviceTaintV1Beta2> taints;

        /**
         * Sets the value of {@link DeviceV1Beta2#getName}
         * @param name Name is unique identifier among all devices managed by the driver in the pool. This parameter is required.
         *             It must be a DNS label.
         * @return {@code this}
         */
        public Builder name(java.lang.String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the value of {@link DeviceV1Beta2#getAllNodes}
         * @param allNodes AllNodes indicates that all nodes have access to the device.
         *                 Must only be set if Spec.PerDeviceNodeSelection is set to true. At most one of NodeName, NodeSelector and AllNodes can be set.
         * @return {@code this}
         */
        public Builder allNodes(java.lang.Boolean allNodes) {
            this.allNodes = allNodes;
            return this;
        }

        /**
         * Sets the value of {@link DeviceV1Beta2#getAttributes}
         * @param attributes Attributes defines the set of attributes for this device.
         *                   The name of each attribute must be unique in that set.
         *                   <p>
         *                   The maximum number of attributes and capacities combined is 32.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder attributes(java.util.Map<java.lang.String, ? extends imports.k8s.DeviceAttributeV1Beta2> attributes) {
            this.attributes = (java.util.Map<java.lang.String, imports.k8s.DeviceAttributeV1Beta2>)attributes;
            return this;
        }

        /**
         * Sets the value of {@link DeviceV1Beta2#getCapacity}
         * @param capacity Capacity defines the set of capacities for this device.
         *                 The name of each capacity must be unique in that set.
         *                 <p>
         *                 The maximum number of attributes and capacities combined is 32.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder capacity(java.util.Map<java.lang.String, ? extends imports.k8s.DeviceCapacityV1Beta2> capacity) {
            this.capacity = (java.util.Map<java.lang.String, imports.k8s.DeviceCapacityV1Beta2>)capacity;
            return this;
        }

        /**
         * Sets the value of {@link DeviceV1Beta2#getConsumesCounters}
         * @param consumesCounters ConsumesCounters defines a list of references to sharedCounters and the set of counters that the device will consume from those counter sets.
         *                         There can only be a single entry per counterSet.
         *                         <p>
         *                         The total number of device counter consumption entries must be &lt;= 32. In addition, the total number in the entire ResourceSlice must be &lt;= 1024 (for example, 64 devices with 16 counters each).
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder consumesCounters(java.util.List<? extends imports.k8s.DeviceCounterConsumptionV1Beta2> consumesCounters) {
            this.consumesCounters = (java.util.List<imports.k8s.DeviceCounterConsumptionV1Beta2>)consumesCounters;
            return this;
        }

        /**
         * Sets the value of {@link DeviceV1Beta2#getNodeName}
         * @param nodeName NodeName identifies the node where the device is available.
         *                 Must only be set if Spec.PerDeviceNodeSelection is set to true. At most one of NodeName, NodeSelector and AllNodes can be set.
         * @return {@code this}
         */
        public Builder nodeName(java.lang.String nodeName) {
            this.nodeName = nodeName;
            return this;
        }

        /**
         * Sets the value of {@link DeviceV1Beta2#getNodeSelector}
         * @param nodeSelector NodeSelector defines the nodes where the device is available.
         *                     Must use exactly one term.
         *                     <p>
         *                     Must only be set if Spec.PerDeviceNodeSelection is set to true. At most one of NodeName, NodeSelector and AllNodes can be set.
         * @return {@code this}
         */
        public Builder nodeSelector(imports.k8s.NodeSelector nodeSelector) {
            this.nodeSelector = nodeSelector;
            return this;
        }

        /**
         * Sets the value of {@link DeviceV1Beta2#getTaints}
         * @param taints If specified, these are the driver-defined taints.
         *               The maximum number of taints is 4.
         *               <p>
         *               This is an alpha field and requires enabling the DRADeviceTaints feature gate.
         * @return {@code this}
         */
        @SuppressWarnings("unchecked")
        public Builder taints(java.util.List<? extends imports.k8s.DeviceTaintV1Beta2> taints) {
            this.taints = (java.util.List<imports.k8s.DeviceTaintV1Beta2>)taints;
            return this;
        }

        /**
         * Builds the configured instance.
         * @return a new instance of {@link DeviceV1Beta2}
         * @throws NullPointerException if any required attribute was not provided
         */
        @Override
        public DeviceV1Beta2 build() {
            return new Jsii$Proxy(this);
        }
    }

    /**
     * An implementation for {@link DeviceV1Beta2}
     */
    @software.amazon.jsii.Internal
    final class Jsii$Proxy extends software.amazon.jsii.JsiiObject implements DeviceV1Beta2 {
        private final java.lang.String name;
        private final java.lang.Boolean allNodes;
        private final java.util.Map<java.lang.String, imports.k8s.DeviceAttributeV1Beta2> attributes;
        private final java.util.Map<java.lang.String, imports.k8s.DeviceCapacityV1Beta2> capacity;
        private final java.util.List<imports.k8s.DeviceCounterConsumptionV1Beta2> consumesCounters;
        private final java.lang.String nodeName;
        private final imports.k8s.NodeSelector nodeSelector;
        private final java.util.List<imports.k8s.DeviceTaintV1Beta2> taints;

        /**
         * Constructor that initializes the object based on values retrieved from the JsiiObject.
         * @param objRef Reference to the JSII managed object.
         */
        protected Jsii$Proxy(final software.amazon.jsii.JsiiObjectRef objRef) {
            super(objRef);
            this.name = software.amazon.jsii.Kernel.get(this, "name", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.allNodes = software.amazon.jsii.Kernel.get(this, "allNodes", software.amazon.jsii.NativeType.forClass(java.lang.Boolean.class));
            this.attributes = software.amazon.jsii.Kernel.get(this, "attributes", software.amazon.jsii.NativeType.mapOf(software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceAttributeV1Beta2.class)));
            this.capacity = software.amazon.jsii.Kernel.get(this, "capacity", software.amazon.jsii.NativeType.mapOf(software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceCapacityV1Beta2.class)));
            this.consumesCounters = software.amazon.jsii.Kernel.get(this, "consumesCounters", software.amazon.jsii.NativeType.listOf(software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceCounterConsumptionV1Beta2.class)));
            this.nodeName = software.amazon.jsii.Kernel.get(this, "nodeName", software.amazon.jsii.NativeType.forClass(java.lang.String.class));
            this.nodeSelector = software.amazon.jsii.Kernel.get(this, "nodeSelector", software.amazon.jsii.NativeType.forClass(imports.k8s.NodeSelector.class));
            this.taints = software.amazon.jsii.Kernel.get(this, "taints", software.amazon.jsii.NativeType.listOf(software.amazon.jsii.NativeType.forClass(imports.k8s.DeviceTaintV1Beta2.class)));
        }

        /**
         * Constructor that initializes the object based on literal property values passed by the {@link Builder}.
         */
        @SuppressWarnings("unchecked")
        protected Jsii$Proxy(final Builder builder) {
            super(software.amazon.jsii.JsiiObject.InitializationMode.JSII);
            this.name = java.util.Objects.requireNonNull(builder.name, "name is required");
            this.allNodes = builder.allNodes;
            this.attributes = (java.util.Map<java.lang.String, imports.k8s.DeviceAttributeV1Beta2>)builder.attributes;
            this.capacity = (java.util.Map<java.lang.String, imports.k8s.DeviceCapacityV1Beta2>)builder.capacity;
            this.consumesCounters = (java.util.List<imports.k8s.DeviceCounterConsumptionV1Beta2>)builder.consumesCounters;
            this.nodeName = builder.nodeName;
            this.nodeSelector = builder.nodeSelector;
            this.taints = (java.util.List<imports.k8s.DeviceTaintV1Beta2>)builder.taints;
        }

        @Override
        public final java.lang.String getName() {
            return this.name;
        }

        @Override
        public final java.lang.Boolean getAllNodes() {
            return this.allNodes;
        }

        @Override
        public final java.util.Map<java.lang.String, imports.k8s.DeviceAttributeV1Beta2> getAttributes() {
            return this.attributes;
        }

        @Override
        public final java.util.Map<java.lang.String, imports.k8s.DeviceCapacityV1Beta2> getCapacity() {
            return this.capacity;
        }

        @Override
        public final java.util.List<imports.k8s.DeviceCounterConsumptionV1Beta2> getConsumesCounters() {
            return this.consumesCounters;
        }

        @Override
        public final java.lang.String getNodeName() {
            return this.nodeName;
        }

        @Override
        public final imports.k8s.NodeSelector getNodeSelector() {
            return this.nodeSelector;
        }

        @Override
        public final java.util.List<imports.k8s.DeviceTaintV1Beta2> getTaints() {
            return this.taints;
        }

        @Override
        @software.amazon.jsii.Internal
        public com.fasterxml.jackson.databind.JsonNode $jsii$toJson() {
            final com.fasterxml.jackson.databind.ObjectMapper om = software.amazon.jsii.JsiiObjectMapper.INSTANCE;
            final com.fasterxml.jackson.databind.node.ObjectNode data = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();

            data.set("name", om.valueToTree(this.getName()));
            if (this.getAllNodes() != null) {
                data.set("allNodes", om.valueToTree(this.getAllNodes()));
            }
            if (this.getAttributes() != null) {
                data.set("attributes", om.valueToTree(this.getAttributes()));
            }
            if (this.getCapacity() != null) {
                data.set("capacity", om.valueToTree(this.getCapacity()));
            }
            if (this.getConsumesCounters() != null) {
                data.set("consumesCounters", om.valueToTree(this.getConsumesCounters()));
            }
            if (this.getNodeName() != null) {
                data.set("nodeName", om.valueToTree(this.getNodeName()));
            }
            if (this.getNodeSelector() != null) {
                data.set("nodeSelector", om.valueToTree(this.getNodeSelector()));
            }
            if (this.getTaints() != null) {
                data.set("taints", om.valueToTree(this.getTaints()));
            }

            final com.fasterxml.jackson.databind.node.ObjectNode struct = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            struct.set("fqn", om.valueToTree("k8s.DeviceV1Beta2"));
            struct.set("data", data);

            final com.fasterxml.jackson.databind.node.ObjectNode obj = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
            obj.set("$jsii.struct", struct);

            return obj;
        }

        @Override
        public final boolean equals(final java.lang.Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            DeviceV1Beta2.Jsii$Proxy that = (DeviceV1Beta2.Jsii$Proxy) o;

            if (!name.equals(that.name)) return false;
            if (this.allNodes != null ? !this.allNodes.equals(that.allNodes) : that.allNodes != null) return false;
            if (this.attributes != null ? !this.attributes.equals(that.attributes) : that.attributes != null) return false;
            if (this.capacity != null ? !this.capacity.equals(that.capacity) : that.capacity != null) return false;
            if (this.consumesCounters != null ? !this.consumesCounters.equals(that.consumesCounters) : that.consumesCounters != null) return false;
            if (this.nodeName != null ? !this.nodeName.equals(that.nodeName) : that.nodeName != null) return false;
            if (this.nodeSelector != null ? !this.nodeSelector.equals(that.nodeSelector) : that.nodeSelector != null) return false;
            return this.taints != null ? this.taints.equals(that.taints) : that.taints == null;
        }

        @Override
        public final int hashCode() {
            int result = this.name.hashCode();
            result = 31 * result + (this.allNodes != null ? this.allNodes.hashCode() : 0);
            result = 31 * result + (this.attributes != null ? this.attributes.hashCode() : 0);
            result = 31 * result + (this.capacity != null ? this.capacity.hashCode() : 0);
            result = 31 * result + (this.consumesCounters != null ? this.consumesCounters.hashCode() : 0);
            result = 31 * result + (this.nodeName != null ? this.nodeName.hashCode() : 0);
            result = 31 * result + (this.nodeSelector != null ? this.nodeSelector.hashCode() : 0);
            result = 31 * result + (this.taints != null ? this.taints.hashCode() : 0);
            return result;
        }
    }
}
