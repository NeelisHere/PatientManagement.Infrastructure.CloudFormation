package org.patientManagement.Vpc;

import org.patientManagement.AwsCloudFormationStack;
import software.amazon.awscdk.services.ec2.Vpc;

public class PatientManagementVpc {
    private static final String VPC_ID = "PatientManagement.VPC";

    public static Vpc createVpc(AwsCloudFormationStack awsCloudFormationStack) {
        return software.amazon.awscdk.services.ec2.Vpc.Builder.create(awsCloudFormationStack, VPC_ID)
                .vpcName(VPC_ID)
                .maxAzs(1)
                .build();
    }
}
