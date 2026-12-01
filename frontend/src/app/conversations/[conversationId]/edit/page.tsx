import { Suspense } from "react";

import { ConversationForm } from "@/components/conversation-form";

interface EditConversationRouteProps {
  params: Promise<{ conversationId: string }>;
}

async function EditConversationContent({
  params,
}: EditConversationRouteProps) {
  const { conversationId } = await params;
  return <ConversationForm conversationId={conversationId} />;
}

export default function EditConversationRoute({
  params,
}: EditConversationRouteProps) {
  return (
    <Suspense
      fallback={
        <main className="page-content">
          <p className="status-message" role="status">
            Loading conversation draft…
          </p>
        </main>
      }
    >
      <EditConversationContent params={params} />
    </Suspense>
  );
}
