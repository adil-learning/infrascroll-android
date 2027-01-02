TITLE="An open bucket"
LEVEL="Intermediate"
NEEDS="aws"
TASK="The bucket shop-invoices is open to the whole world. Close it, and protect the data:
  1. block all public access,
  2. remove the policy that lets everybody read,
  3. turn on versioning,
  4. delete old versions after 30 days with a lifecycle rule.
The AWS here is a free simulation inside your lab. The commands are the real ones:  aws s3 ls"
HINT="aws s3api get-bucket-policy / delete-bucket-policy / put-public-access-block / put-bucket-versioning / put-bucket-lifecycle-configuration.
'aws s3api help' lists them. The rule needs NoncurrentVersionExpiration with NoncurrentDays."
setup() {
  curl -fs -X POST http://aws:5000/moto-api/reset
  aws s3 mb s3://shop-invoices
  aws s3api delete-public-access-block --bucket shop-invoices || true
  aws s3api put-bucket-policy --bucket shop-invoices --policy '{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":"*","Action":"s3:GetObject","Resource":"arn:aws:s3:::shop-invoices/*"}]}'
  echo "invoice 1" | aws s3 cp - s3://shop-invoices/2027/1.txt
}
check() {
  test_that "all four public access blocks are on" sh_ok 'aws s3api get-public-access-block --bucket shop-invoices | jq -e "[.PublicAccessBlockConfiguration[]] | length == 4 and all"'
  test_that "no policy for everybody" sh_ok '! aws s3api get-bucket-policy --bucket shop-invoices --query Policy --output text 2>/dev/null | grep -qE "\"Principal\": ?(\"\*\"|\{\"AWS\": ?\"\*\")"'
  test_that "versioning is on" sh_ok '[ "$(aws s3api get-bucket-versioning --bucket shop-invoices --query Status --output text)" = Enabled ]'
  test_that "old versions go after 30 days" sh_ok 'aws s3api get-bucket-lifecycle-configuration --bucket shop-invoices | jq -e ".Rules[] | select(.Status==\"Enabled\") | .NoncurrentVersionExpiration.NoncurrentDays == 30"'
  test_that "the invoice is still there" aws s3 ls s3://shop-invoices/2027/1.txt
}
solution() {
  aws s3api put-public-access-block --bucket shop-invoices --public-access-block-configuration BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true
  aws s3api delete-bucket-policy --bucket shop-invoices
  aws s3api put-bucket-versioning --bucket shop-invoices --versioning-configuration Status=Enabled
  aws s3api put-bucket-lifecycle-configuration --bucket shop-invoices --lifecycle-configuration '{"Rules":[{"ID":"old-versions","Status":"Enabled","Filter":{"Prefix":""},"NoncurrentVersionExpiration":{"NoncurrentDays":30}}]}'
}
