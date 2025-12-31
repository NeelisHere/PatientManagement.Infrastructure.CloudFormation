package org.patientManagement;

import com.amazonaws.services.opsworks.model.EcsCluster;
import org.patientManagement.Ecs.PatientManagementEcs;
import org.patientManagement.Vpc.PatientManagementVpc;
import software.amazon.awscdk.*;
import software.amazon.awscdk.services.ec2.Vpc;
import software.amazon.awscdk.services.ecs.Cluster;

public class AwsCloudFormationStack extends Stack {
    private final Vpc vpc;
    private final Cluster ecsCluster;

    public AwsCloudFormationStack(final App scope, final String id, final StackProps props) {
        super(scope, id, props);
        this.vpc = PatientManagementVpc.createVpc(this);
        PatientManagementEcs patientManagementEcs = new PatientManagementEcs(this);
        this.ecsCluster = patientManagementEcs.getEcsCluster();
    }


}
