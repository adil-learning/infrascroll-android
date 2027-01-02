TITLE="Build a network with a private database subnet"
LEVEL="Advanced"
NEEDS="aws"
TASK="Write network.sh. It builds with the aws command line:
  - a VPC 10.20.0.0/16 with the tag Name=shop
  - a public subnet 10.20.1.0/24 (tag Name=shop-public) with a route to an internet gateway
  - a private subnet 10.20.2.0/24 (tag Name=shop-private) WITHOUT a route to the internet gateway
  - a security group 'web' that allows port 443 from everywhere
  - a security group 'db' that allows port 5432 ONLY from the group 'web'
Then run it. To start again with an empty cloud:  curl -X POST http://aws:5000/moto-api/reset"
HINT="Commands: aws ec2 create-vpc, create-subnet, create-internet-gateway, attach-internet-gateway, create-route-table, create-route,
associate-route-table, create-security-group, authorize-security-group-ingress (with --source-group for 'db').
--query Vpc.VpcId --output text gives only the id, so you can keep it in a variable."
setup() { curl -fs -X POST http://aws:5000/moto-api/reset; }
q() { aws ec2 "$@" --output text 2>/dev/null; }
check() {
  local vpc pub prv web; vpc=$(q describe-vpcs --filters Name=tag:Name,Values=shop --query 'Vpcs[0].VpcId')
  pub=$(q describe-subnets --filters Name=tag:Name,Values=shop-public --query 'Subnets[0].SubnetId'); prv=$(q describe-subnets --filters Name=tag:Name,Values=shop-private --query 'Subnets[0].SubnetId')
  web=$(q describe-security-groups --filters Name=group-name,Values=web --query 'SecurityGroups[0].GroupId')
  export vpc pub prv web; export -f q
  test_that "network.sh exists" test -s network.sh
  test_that "the VPC has the right range" sh_ok '[ "$(q describe-vpcs --vpc-ids "$vpc" --query "Vpcs[0].CidrBlock")" = 10.20.0.0/16 ]'
  test_that "both subnets have the right range" sh_ok '[ "$(q describe-subnets --subnet-ids "$pub" "$prv" --query "sort_by(Subnets,&CidrBlock)[].CidrBlock" | tr "\t" " ")" = "10.20.1.0/24 10.20.2.0/24" ]'
  test_that "the public subnet reaches the internet gateway" sh_ok 'q describe-route-tables --filters Name=association.subnet-id,Values=$pub --query "RouteTables[].Routes[].GatewayId" | grep -q igw-'
  test_that "the private subnet does not" sh_ok '[ -n "$prv" ] && [ "$prv" != None ] && ! q describe-route-tables --filters Name=association.subnet-id,Values=$prv --query "RouteTables[].Routes[].GatewayId" | grep -q igw- && ! q describe-route-tables --filters Name=vpc-id,Values=$vpc Name=association.main,Values=true --query "RouteTables[].Routes[].GatewayId" | grep -q igw-'
  test_that "web allows 443 from everywhere" sh_ok 'aws ec2 describe-security-groups --group-ids "$web" | jq -e ".SecurityGroups[0].IpPermissions | length == 1 and .[0].FromPort == 443 and .[0].IpRanges[0].CidrIp == \"0.0.0.0/0\""'
  test_that "db allows 5432 only from web" sh_ok 'aws ec2 describe-security-groups --filters Name=group-name,Values=db | jq -e --arg w "$web" ".SecurityGroups[0].IpPermissions | length == 1 and .[0].FromPort == 5432 and .[0].UserIdGroupPairs[0].GroupId == \$w and (.[0].IpRanges | length == 0)"'
}
solution() {
  cat > network.sh <<'C'
#!/bin/bash
set -euo pipefail
tag() { echo "ResourceType=$1,Tags=[{Key=Name,Value=$2}]"; }
vpc=$(aws ec2 create-vpc --cidr-block 10.20.0.0/16 --tag-specifications "$(tag vpc shop)" --query Vpc.VpcId --output text)
public=$(aws ec2 create-subnet --vpc-id "$vpc" --cidr-block 10.20.1.0/24 --tag-specifications "$(tag subnet shop-public)" --query Subnet.SubnetId --output text)
aws ec2 create-subnet --vpc-id "$vpc" --cidr-block 10.20.2.0/24 --tag-specifications "$(tag subnet shop-private)" > /dev/null
gateway=$(aws ec2 create-internet-gateway --query InternetGateway.InternetGatewayId --output text)
aws ec2 attach-internet-gateway --internet-gateway-id "$gateway" --vpc-id "$vpc"
routes=$(aws ec2 create-route-table --vpc-id "$vpc" --query RouteTable.RouteTableId --output text)
aws ec2 create-route --route-table-id "$routes" --destination-cidr-block 0.0.0.0/0 --gateway-id "$gateway" > /dev/null
aws ec2 associate-route-table --route-table-id "$routes" --subnet-id "$public" > /dev/null
web=$(aws ec2 create-security-group --group-name web --description web --vpc-id "$vpc" --query GroupId --output text)
aws ec2 authorize-security-group-ingress --group-id "$web" --protocol tcp --port 443 --cidr 0.0.0.0/0 > /dev/null
db=$(aws ec2 create-security-group --group-name db --description database --vpc-id "$vpc" --query GroupId --output text)
aws ec2 authorize-security-group-ingress --group-id "$db" --protocol tcp --port 5432 --source-group "$web" > /dev/null
C
  bash network.sh
}
